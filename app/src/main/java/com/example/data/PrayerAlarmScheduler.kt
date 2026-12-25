package com.example.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AdhanVoice
import com.example.model.CityPrayerSettings
import com.example.model.PrayerAlertMode
import com.example.model.PrayerTimesData
import com.example.model.ScheduledPrayerAlert
import com.example.model.WorldCity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val isRescheduleAction = action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

        if (isRescheduleAction) {
            val reason = when (action) {
                Intent.ACTION_BOOT_COMPLETED,
                "android.intent.action.QUICKBOOT_POWERON",
                "com.htc.intent.action.QUICKBOOT_POWERON" -> "boot_completed"
                Intent.ACTION_TIME_CHANGED -> "time_changed"
                Intent.ACTION_TIMEZONE_CHANGED -> "timezone_changed"
                Intent.ACTION_DATE_CHANGED -> "date_changed"
                Intent.ACTION_MY_PACKAGE_REPLACED -> "package_replaced"
                "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" -> "exact_alarm_perm_changed"
                else -> "system_broadcast"
            }
            val pending: PendingResult? = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    rescheduleEverythingOffline(context, reason = reason, clearActiveIqama = true)
                } catch (e: Exception) {
                    PrayerDiagnostics.recordError(context, "Reschedule failed ($reason): ${e.message}")
                } finally {
                    pending?.finish()
                }
            }
            return
        }

        val title = intent.getStringExtra("title") ?: context.getString(R.string.app_name)
        val body = intent.getStringExtra("body").orEmpty()
        val modeId = intent.getStringExtra("alertModeId") ?: PrayerAlertMode.ADHAN.id
        val voiceId = intent.getStringExtra("voiceId") ?: AdhanVoice.MAKKAH.id
        val customUri = intent.getStringExtra("customSoundUri").orEmpty()
        val prayerKey = intent.getStringExtra("prayerKey").orEmpty()
        val useAlarmStream = intent.getBooleanExtra("useAlarmStream", true)
        val notifId = intent.getIntExtra("notifId", (System.currentTimeMillis() % Int.MAX_VALUE).toInt())

        // Always resolve the CURRENT active versioned channel dynamically instead of trusting stale intent extras
        val intentChannelId = intent.getStringExtra("channelId").orEmpty()
        val channelId = when {
            intentChannelId.startsWith(PrayerAlarmScheduler.BASE_PRE_PRAYER) ->
                PrayerAlarmScheduler.ensureAndResolvePrePrayerChannel(context)
            intentChannelId.startsWith(PrayerAlarmScheduler.BASE_IQAMA) ->
                PrayerAlarmScheduler.ensureAndResolveIqamaChannel(context)
            else ->
                PrayerAlarmScheduler.ensureAndResolveChannel(
                    context = context,
                    mode = PrayerAlertMode.fromId(modeId),
                    voice = AdhanVoice.fromId(voiceId),
                    useAlarmStream = useAlarmStream
                )
        }

        if (prayerKey.isNotBlank()) {
            PrayerDiagnostics.recordAlarmFired(context, prayerKey)
        }

        val masterSettings = runCatching {
            AppPreferencesStore(context).readNotificationMasterSettingsSync()
        }.getOrDefault(com.example.model.NotificationMasterSettings())

        val shown = PrayerAlarmScheduler.showPrayerNotification(
            context = context,
            channelId = channelId,
            title = title,
            body = body,
            alertModeId = modeId,
            voiceId = voiceId,
            customSoundUri = customUri,
            prayerKey = prayerKey,
            useAlarmStream = useAlarmStream,
            notifId = notifId,
            masterSettings = masterSettings
        )

        val pending: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (shown) {
                    runCatching {
                        NoorNotificationOrchestrator.dispatchNotification(
                            context = context,
                            title = title,
                            body = body,
                            category = com.example.model.NotificationCategory.PRAYER,
                            targetSection = com.example.model.NotificationTargetSection.PRAYER.id,
                            targetArg = prayerKey,
                            source = "prayer",
                            dedupeKey = "prayer_${prayerKey}_${LocalTimeEngine.todayIsoInTimeZone(null)}_$notifId",
                            customChannelId = channelId,
                            postSystemNotification = false
                        )
                    }
                }
                if (prayerKey.isNotBlank()) {
                    runCatching {
                        NoorNotificationOrchestrator.scheduleAfterPrayerAzkar(context, prayerKey)
                    }
                    // When a primary Adhan alarm fires, schedule tomorrow's occurrence offline
                    // WITHOUT wiping today's pending post-Adhan Iqama alarm!
                    rescheduleEverythingOffline(
                        context = context,
                        reason = "after_alarm_$prayerKey",
                        clearActiveIqama = false,
                        firedPrayerKeyForIqama = prayerKey
                    )
                }
            } catch (e: Exception) {
                PrayerDiagnostics.recordError(context, "Post-alarm failed ($prayerKey): ${e.message}")
            } finally {
                pending?.finish()
            }
        }
    }

    internal suspend fun rescheduleEverythingOffline(
        context: Context,
        reason: String = "receiver_reschedule",
        clearActiveIqama: Boolean = true,
        firedPrayerKeyForIqama: String? = null
    ) {
        val store = AppPreferencesStore(context)
        val isArabic = store.appLanguageFlow.first() == "ar"
        val timeFormatPref = store.timeFormatPrefFlow.first()
        val use24Hour = TimeDateFormatter.resolveUse24Hour(timeFormatPref, context)
        val loc = store.locationFlow.first()
        val city = loc.toWorldCity()
        val hijriOffset = store.hijriDayOffsetFlow.first()
        val settings = store.citySettingsMapFlow.first()[city.id] ?: CityPrayerSettings.forCity(city)
        val times = OfflinePrayerCalculator.calculateForCity(
            city = city,
            settings = settings,
            usesFallbackLocation = loc.isFallback,
            hijriDayOffset = hijriOffset
        )
        PrayerAlarmScheduler.scheduleAll(
            context = context,
            city = city,
            todayTimes = times,
            settings = settings,
            isArabic = isArabic,
            hijriDayOffset = hijriOffset,
            reason = reason,
            clearActiveIqama = clearActiveIqama,
            scheduleTodayIqamaForPrayerKey = firedPrayerKeyForIqama,
            use24Hour = use24Hour
        )
        runCatching {
            val ramadanEnabled = store.ramadanNotifEnabledFlow.first()
            val ramadanInfo = com.example.model.RamadanCountdownCalculator.calculate(timeZoneId = city.timeZoneId)
            RamadanNotificationScheduler.scheduleMilestones(
                context = context,
                info = ramadanInfo,
                timeZoneId = city.timeZoneId,
                enabled = ramadanEnabled,
                isArabic = isArabic
            )
            val imsakLead = store.imsakLeadMinutesFlow.first()
            val suhoorEnabled = store.suhoorAlertEnabledFlow.first()
            val suhoorWake = store.suhoorWakeLeadMinFlow.first()
            val iftarEnabled = store.iftarAlertEnabledFlow.first()
            val preMaghrib = store.preMaghribAlertMinFlow.first()
            val imsakSchedule = com.example.model.ImsakiyahCalculator.generateSchedule(
                city = city,
                settings = settings,
                imsakMinutesBeforeFajr = imsakLead
            )
            ImsakiyahNotificationScheduler.scheduleNextAlerts(
                context = context,
                schedule = imsakSchedule,
                suhoorEnabled = suhoorEnabled,
                suhoorWakeLeadMinutes = suhoorWake,
                iftarEnabled = iftarEnabled,
                preMaghribMinutes = preMaghrib,
                isArabic = isArabic,
                use24Hour = use24Hour
            )
        }
        runCatching {
            NoorNotificationOrchestrator.rescheduleAllOffline(context, reason = reason)
        }
    }
}

object PrayerAlarmScheduler {
    private const val CHANNEL_PREFS = "noor_adhan_channels"
    private const val DEFAULT_CHANNEL_VERSION = 3

    private const val BASE_MAKKAH = "noor_adhan_makkah"
    private const val BASE_MADINAH = "noor_adhan_madinah"
    private const val BASE_ALAFASY = "noor_adhan_alafasy"
    private const val BASE_FAJR = "noor_adhan_fajr"
    private const val BASE_SHORT = "noor_adhan_short"

    private const val BASE_MAKKAH_ALARM = "noor_adhan_makkah_alarm"
    private const val BASE_MADINAH_ALARM = "noor_adhan_madinah_alarm"
    private const val BASE_ALAFASY_ALARM = "noor_adhan_alafasy_alarm"
    private const val BASE_FAJR_ALARM = "noor_adhan_fajr_alarm"
    private const val BASE_SHORT_ALARM = "noor_adhan_short_alarm"
    internal const val BASE_PRE_PRAYER = "noor_pre_prayer"
    internal const val BASE_IQAMA = "noor_iqama"

    private val LEGACY_CHANNEL_IDS = listOf(
        "noor_adhan_makkah_v2",
        "noor_adhan_madinah_v2",
        "noor_adhan_alafasy_v2",
        "noor_adhan_fajr_v2",
        "noor_adhan_short_v2",
        "noor_adhan_makkah_alarm_v2",
        "noor_adhan_madinah_alarm_v2",
        "noor_adhan_alafasy_alarm_v2",
        "noor_adhan_fajr_alarm_v2",
        "noor_adhan_short_alarm_v2",
        "noor_adhan_silent_v2",
        "noor_adhan_custom_v2",
        "noor_pre_prayer_v2",
        "noor_iqama_v2"
    )

    const val CHANNEL_ADHAN_DEFAULT = "${BASE_MAKKAH}_v$DEFAULT_CHANNEL_VERSION"
    const val CHANNEL_ADHAN_ALARM = "${BASE_MAKKAH_ALARM}_v$DEFAULT_CHANNEL_VERSION"
    const val CHANNEL_ADHAN_VIBRATE = "noor_adhan_silent_v$DEFAULT_CHANNEL_VERSION"
    const val CHANNEL_CUSTOM = "noor_adhan_custom_v$DEFAULT_CHANNEL_VERSION"
    const val CHANNEL_PRE_PRAYER = "${BASE_PRE_PRAYER}_v$DEFAULT_CHANNEL_VERSION"
    const val CHANNEL_IQAMA = "${BASE_IQAMA}_v$DEFAULT_CHANNEL_VERSION"

    private const val BASE_REQUEST_CODE = 2000
    private const val MAX_REQUEST_SLOTS = 32
    private const val BASE_IQAMA_ACTIVE_CODE = 2400
    private const val ACTIVE_IQAMA_SLOTS = 5
    val PRAYER_KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    val PRAYER_NAMES_AR = mapOf(
        "fajr" to "الفجر",
        "dhuhr" to "الظهر",
        "asr" to "العصر",
        "maghrib" to "المغرب",
        "isha" to "العشاء"
    )
    val PRAYER_NAMES_EN = mapOf(
        "fajr" to "Fajr",
        "dhuhr" to "Dhuhr",
        "asr" to "Asr",
        "maghrib" to "Maghrib",
        "isha" to "Isha"
    )

    private data class ChannelSpec(
        val baseKey: String,
        val label: String,
        val voice: AdhanVoice,
        val useAlarmAttrs: Boolean,
        val importance: Int = NotificationManager.IMPORTANCE_HIGH
    )

    private val SOUND_CHANNEL_SPECS = listOf(
        ChannelSpec(BASE_MAKKAH, "أذان مكة المكرمة (الشيخ علي ملا)", AdhanVoice.MAKKAH, false),
        ChannelSpec(BASE_MADINAH, "أذان المسجد النبوي (المدينة المنورة)", AdhanVoice.MADINAH, false),
        ChannelSpec(BASE_ALAFASY, "أذان الجمعة — الحرم المكي", AdhanVoice.ALAFASY, false),
        ChannelSpec(BASE_FAJR, "أذان الفجر — الحرم المكي (مستقل)", AdhanVoice.FAJR_SPECIAL, false),
        ChannelSpec(BASE_SHORT, "تنبيه صلاة قصير", AdhanVoice.SHORT_TONE, false),
        ChannelSpec(BASE_MAKKAH_ALARM, "أذان مكة المكرمة (وضع المنبّه)", AdhanVoice.MAKKAH, true),
        ChannelSpec(BASE_MADINAH_ALARM, "أذان المسجد النبوي (وضع المنبّه)", AdhanVoice.MADINAH, true),
        ChannelSpec(BASE_ALAFASY_ALARM, "أذان الجمعة — الحرم المكي (وضع المنبّه)", AdhanVoice.ALAFASY, true),
        ChannelSpec(BASE_FAJR_ALARM, "أذان الفجر (وضع المنبّه)", AdhanVoice.FAJR_SPECIAL, true),
        ChannelSpec(BASE_SHORT_ALARM, "تنبيه قصير (وضع المنبّه)", AdhanVoice.SHORT_TONE, true),
        ChannelSpec(BASE_PRE_PRAYER, "تذكير قبل الصلاة", AdhanVoice.SHORT_TONE, false, NotificationManager.IMPORTANCE_DEFAULT),
        ChannelSpec(BASE_IQAMA, "تنبيه الإقامة", AdhanVoice.SHORT_TONE, false, NotificationManager.IMPORTANCE_HIGH)
    )

    private fun channelPrefs(context: Context) =
        context.getSharedPreferences(CHANNEL_PREFS, Context.MODE_PRIVATE)

    private fun getChannelVersion(context: Context, baseKey: String): Int =
        channelPrefs(context).getInt("ver_$baseKey", DEFAULT_CHANNEL_VERSION).coerceAtLeast(DEFAULT_CHANNEL_VERSION)

    private fun versionedId(context: Context, baseKey: String): String =
        "${baseKey}_v${getChannelVersion(context, baseKey)}"

    private fun baseKeyFor(mode: PrayerAlertMode, voice: AdhanVoice, useAlarmStream: Boolean): String? {
        return when (mode) {
            PrayerAlertMode.SILENT -> null
            PrayerAlertMode.SHORT -> if (useAlarmStream) BASE_SHORT_ALARM else BASE_SHORT
            PrayerAlertMode.ADHAN -> when (voice) {
                AdhanVoice.MAKKAH -> if (useAlarmStream) BASE_MAKKAH_ALARM else BASE_MAKKAH
                AdhanVoice.MADINAH -> if (useAlarmStream) BASE_MADINAH_ALARM else BASE_MADINAH
                AdhanVoice.ALAFASY -> if (useAlarmStream) BASE_ALAFASY_ALARM else BASE_ALAFASY
                AdhanVoice.FAJR_SPECIAL -> if (useAlarmStream) BASE_FAJR_ALARM else BASE_FAJR
                AdhanVoice.SHORT_TONE -> if (useAlarmStream) BASE_SHORT_ALARM else BASE_SHORT
                AdhanVoice.CUSTOM -> null
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else true
    }

    /**
     * Uses numeric `android.resource://<pkg>/<resId>` URIs for maximum compatibility
     * with Android 8–16 NotificationChannels across OEMs.
     */
    fun rawUriFor(context: Context, voice: AdhanVoice): Uri? {
        return AdhanAudioPlayer.rawNumericUriFor(context, voice.rawResName)
    }

    /** Backward-compatible 3-arg overload returning default v3 channel IDs for pure JVM calls. */
    fun channelIdFor(mode: PrayerAlertMode, voice: AdhanVoice, useAlarmStream: Boolean): String {
        val base = baseKeyFor(mode, voice, useAlarmStream)
        return when {
            mode == PrayerAlertMode.SILENT -> CHANNEL_ADHAN_VIBRATE
            voice == AdhanVoice.CUSTOM && mode == PrayerAlertMode.ADHAN -> CHANNEL_CUSTOM
            base != null -> "${base}_v$DEFAULT_CHANNEL_VERSION"
            else -> CHANNEL_ADHAN_DEFAULT
        }
    }

    /** Context-aware overload returning the active dynamically versioned channel ID. */
    fun channelIdFor(context: Context, mode: PrayerAlertMode, voice: AdhanVoice, useAlarmStream: Boolean): String {
        val base = baseKeyFor(mode, voice, useAlarmStream)
        return when {
            mode == PrayerAlertMode.SILENT -> CHANNEL_ADHAN_VIBRATE
            voice == AdhanVoice.CUSTOM && mode == PrayerAlertMode.ADHAN -> CHANNEL_CUSTOM
            base != null -> versionedId(context, base)
            else -> versionedId(context, BASE_MAKKAH)
        }
    }

    fun ensureAndResolveChannel(
        context: Context,
        mode: PrayerAlertMode,
        voice: AdhanVoice,
        useAlarmStream: Boolean
    ): String {
        ensureChannels(context)
        return channelIdFor(context, mode, voice, useAlarmStream)
    }

    fun ensureAndResolvePrePrayerChannel(context: Context): String {
        ensureChannels(context)
        return versionedId(context, BASE_PRE_PRAYER)
    }

    fun ensureAndResolveIqamaChannel(context: Context): String {
        ensureChannels(context)
        return versionedId(context, BASE_IQAMA)
    }

    /**
     * Forces fresh channel IDs for every sound-bearing Adhan channel and deletes the old ones,
     * recovering cleanly if a user or OEM ROM previously silenced or corrupted a channel sound.
     */
    fun rebuildAllChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val prefs = channelPrefs(context)
            val editor = prefs.edit()
            SOUND_CHANNEL_SPECS.forEach { spec ->
                val curVer = getChannelVersion(context, spec.baseKey)
                runCatching { nm.deleteNotificationChannel("${spec.baseKey}_v$curVer") }
                editor.putInt("ver_${spec.baseKey}", curVer + 1)
            }
            editor.apply()
        }
        ensureChannels(context)
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Delete obsolete legacy v2 channels so users never see stale tone-less duplicates
        LEGACY_CHANNEL_IDS.forEach { legacyId ->
            runCatching { nm.deleteNotificationChannel(legacyId) }
        }

        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val notifAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val shortUri = rawUriFor(context, AdhanVoice.SHORT_TONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val prefs = channelPrefs(context)
        SOUND_CHANNEL_SPECS.forEach { spec ->
            val expectedUri = rawUriFor(context, spec.voice) ?: shortUri
            var ver = getChannelVersion(context, spec.baseKey)
            var activeId = "${spec.baseKey}_v$ver"
            val existing = nm.getNotificationChannel(activeId)

            val needsBump = existing != null && (
                existing.importance == NotificationManager.IMPORTANCE_NONE ||
                    existing.sound == null ||
                    existing.sound != expectedUri
                )

            if (needsBump) {
                runCatching { nm.deleteNotificationChannel(activeId) }
                ver += 1
                prefs.edit().putInt("ver_${spec.baseKey}", ver).apply()
                activeId = "${spec.baseKey}_v$ver"
            }

            if (existing == null || needsBump) {
                val attrs = if (spec.useAlarmAttrs) alarmAttrs else notifAttrs
                nm.createNotificationChannel(
                    NotificationChannel(activeId, spec.label, spec.importance).apply {
                        setSound(expectedUri, attrs)
                        enableVibration(true)
                        description = spec.label
                    }
                )
            }
        }

        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ADHAN_VIBRATE, "الأذان (صامت / اهتزاز)", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_CUSTOM, "الأذان (ملف صوتي مخصص)", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null) // AdhanAudioPlayer plays user's chosen local audio URI with fallback
                enableVibration(true)
            }
        )
    }

    fun showPrayerNotification(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        alertModeId: String = PrayerAlertMode.ADHAN.id,
        voiceId: String = AdhanVoice.MAKKAH.id,
        customSoundUri: String = "",
        prayerKey: String = "",
        useAlarmStream: Boolean = true,
        notifId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
        masterSettings: com.example.model.NotificationMasterSettings? = null
    ): Boolean {
        ensureChannels(context)
        if (masterSettings != null) {
            val gate = NoorNotificationOrchestrator.evaluateDispatchGate(
                context = context,
                settings = masterSettings,
                category = com.example.model.NotificationCategory.PRAYER,
                isPrayerAdhan = true,
                skipPermissionCheck = true
            )
            if (gate is DispatchGateDecision.Blocked) {
                PrayerDiagnostics.recordError(context, "${gate.status}: ${gate.reasonMessage}")
                return false
            }
        }
        val osEnabled = runCatching {
            androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
        if (!hasNotificationPermission(context) || !osEnabled) {
            PrayerDiagnostics.recordNotificationBlocked(context)
            return false
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NoorNotificationOrchestrator.EXTRA_DEEP_LINK_SECTION, com.example.model.NotificationTargetSection.PRAYER.id)
            putExtra(NoorNotificationOrchestrator.EXTRA_DEEP_LINK_ARG, prayerKey)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lockVisibility = masterSettings?.let {
            NoorNotificationOrchestrator.lockScreenVisibilityCompat(it.lockScreenVisibility())
        } ?: NotificationCompat.VISIBILITY_PUBLIC

        val accentArgb = runCatching {
            AppPreferencesStore(context).readSeasonAccentArgbSync()
        }.getOrDefault(0xFF0B6E4F.toInt())

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setColor(accentArgb)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(lockVisibility)
            .setContentIntent(contentPi)
            .setAutoCancel(true)

        if (masterSettings != null && !masterSettings.vibrationEnabled) {
            builder.setVibrate(longArrayOf(0L))
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            val mode = PrayerAlertMode.fromId(alertModeId)
            val voice = AdhanVoice.fromId(voiceId)
            if (mode == PrayerAlertMode.SILENT) {
                builder.setSound(null)
            } else {
                rawUriFor(context, voice)?.let { builder.setSound(it) }
            }
        }

        val postResult = runCatching {
            nm.notify(notifId, builder.build())
        }
        postResult.onFailure { err ->
            PrayerDiagnostics.recordError(context, "notify() failed: ${err.message}")
            return false
        }

        // If user selected a local custom audio file, play it via AdhanAudioPlayer (strong ref + AudioFocus + built-in MP3 fallback)
        if (alertModeId == PrayerAlertMode.ADHAN.id &&
            voiceId == AdhanVoice.CUSTOM.id
        ) {
            AdhanAudioPlayer.playCustomUriOnAlarm(
                context = context,
                customSoundUri = customSoundUri,
                prayerKey = prayerKey,
                useAlarmStream = useAlarmStream
            )
        }
        return true
    }

    fun sendTestNotification(
        context: Context,
        settings: CityPrayerSettings,
        prayerKey: String,
        cityName: String,
        isArabic: Boolean
    ) {
        val mode = settings.effectiveAlertMode(prayerKey)
        val voice = settings.effectiveVoice(prayerKey)
        val channelId = ensureAndResolveChannel(context, mode, voice, settings.useAlarmStream)
        val label = if (isArabic) PRAYER_NAMES_AR[prayerKey] ?: prayerKey else PRAYER_NAMES_EN[prayerKey] ?: prayerKey
        val title = if (isArabic) "تجربة تنبيه أذان $label" else "Test $label Adhan Alert"
        val body = if (isArabic) {
            "$cityName • ${mode.nameAr} • ${voice.nameAr}"
        } else {
            "$cityName • ${mode.nameEn} • ${voice.nameEn}"
        }
        showPrayerNotification(
            context = context,
            channelId = channelId,
            title = title,
            body = body,
            alertModeId = mode.id,
            voiceId = voice.id,
            customSoundUri = settings.effectiveCustomUri(prayerKey),
            prayerKey = prayerKey,
            useAlarmStream = settings.useAlarmStream,
            notifId = 9900 + PRAYER_KEYS.indexOf(prayerKey).coerceAtLeast(0)
        )
    }

    fun previewVoice(context: Context, voice: AdhanVoice, customSoundUri: String = "", onComplete: () -> Unit = {}) {
        AdhanAudioPlayer.play(
            context = context,
            voice = voice,
            useFullRecording = false,
            useAlarmStream = false,
            customSoundUri = customSoundUri,
            onComplete = onComplete,
            onError = { onComplete() }
        )
    }

    fun stopPreview() {
        AdhanAudioPlayer.stop()
    }

    fun previewSound(context: Context, soundOption: com.example.model.PrayerSoundOption, customSoundUri: String) {
        when (soundOption) {
            com.example.model.PrayerSoundOption.VIBRATE -> stopPreview()
            com.example.model.PrayerSoundOption.CUSTOM -> previewVoice(context, AdhanVoice.CUSTOM, customSoundUri)
            com.example.model.PrayerSoundOption.ALARM -> previewVoice(context, AdhanVoice.MAKKAH)
            else -> previewVoice(context, AdhanVoice.SHORT_TONE)
        }
    }

    fun cancelAll(context: Context, clearActiveIqama: Boolean = true) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (i in 0 until MAX_REQUEST_SLOTS) {
            cancelSlot(context, alarm, BASE_REQUEST_CODE + i)
        }
        if (clearActiveIqama) {
            for (i in 0 until ACTIVE_IQAMA_SLOTS) {
                cancelSlot(context, alarm, BASE_IQAMA_ACTIVE_CODE + i)
            }
        }
    }

    private fun cancelSlot(context: Context, alarm: AlarmManager, requestCode: Int) {
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, PrayerAlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarm.cancel(pi)
            pi.cancel()
        }
    }

    /**
     * Queries the real Android PendingIntent registry to count how many prayer / pre-alert / Iqama
     * alarms are currently registered with the OS.
     */
    fun countActiveScheduledAlarms(context: Context): Int {
        var count = 0
        for (i in 0 until MAX_REQUEST_SLOTS) {
            val pi = PendingIntent.getBroadcast(
                context,
                BASE_REQUEST_CODE + i,
                Intent(context, PrayerAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) count++
        }
        for (i in 0 until ACTIVE_IQAMA_SLOTS) {
            val pi = PendingIntent.getBroadcast(
                context,
                BASE_IQAMA_ACTIVE_CODE + i,
                Intent(context, PrayerAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) count++
        }
        return count
    }

    /**
     * Pure calculation returning the exact next scheduled alert for each of the 5 prayers
     * in the city's IANA timezone (also safe to call from JVM unit tests when `usesExactAlarm` is passed).
     * Automatically recomputes `todayTimes` if stale for `city` / `nowMs`.
     */
    fun buildSchedulePlan(
        city: WorldCity,
        todayTimes: PrayerTimesData,
        settings: CityPrayerSettings,
        nowMs: Long = System.currentTimeMillis(),
        hijriDayOffset: Int = 0,
        usesExactAlarm: Boolean = true
    ): List<ScheduledPrayerAlert> {
        val tz = LocalTimeEngine.resolveTimeZone(city.timeZoneId)
        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = nowMs }
        val expectedGreg = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).apply {
            timeZone = tz
        }.format(todayCal.time)
        val calcMethod = PrayerCalcMethod.fromId(settings.calcMethodId)
        val expectedFajrAngle = settings.effectiveFajrAngle(calcMethod.fajrAngle)
        val freshTodayTimes = if (
            todayTimes.cityId != city.id ||
            todayTimes.timeZoneId != tz.id ||
            todayTimes.gregorianDate != expectedGreg ||
            todayTimes.methodId != settings.calcMethodId ||
            todayTimes.madhabId != settings.asrMadhabId ||
            todayTimes.highLatRuleId != settings.highLatRuleId ||
            todayTimes.usedElevationDip != settings.useElevationAdjustment ||
            kotlin.math.abs(todayTimes.effectiveFajrAngle - expectedFajrAngle) > 0.001
        ) {
            OfflinePrayerCalculator.calculateForCity(
                city = city,
                settings = settings,
                year = todayCal.get(Calendar.YEAR),
                month0Based = todayCal.get(Calendar.MONTH),
                dayOfMonth = todayCal.get(Calendar.DAY_OF_MONTH),
                hijriDayOffset = hijriDayOffset,
                nowMs = nowMs
            )
        } else {
            todayTimes
        }

        val tomorrowCal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrowTimes = OfflinePrayerCalculator.calculateForCity(
            city = city,
            settings = settings,
            year = tomorrowCal.get(Calendar.YEAR),
            month0Based = tomorrowCal.get(Calendar.MONTH),
            dayOfMonth = tomorrowCal.get(Calendar.DAY_OF_MONTH),
            hijriDayOffset = hijriDayOffset,
            nowMs = tomorrowCal.timeInMillis
        )

        val todayMap = mapOf(
            "fajr" to freshTodayTimes.fajr,
            "dhuhr" to freshTodayTimes.dhuhr,
            "asr" to freshTodayTimes.asr,
            "maghrib" to freshTodayTimes.maghrib,
            "isha" to freshTodayTimes.isha
        )
        val tomorrowMap = mapOf(
            "fajr" to tomorrowTimes.fajr,
            "dhuhr" to tomorrowTimes.dhuhr,
            "asr" to tomorrowTimes.asr,
            "maghrib" to tomorrowTimes.maghrib,
            "isha" to tomorrowTimes.isha
        )

        return PRAYER_KEYS.mapNotNull { key ->
            if (!settings.isPrayerEnabled(key)) return@mapNotNull null
            val todayTime = todayMap[key].orEmpty()
            val tomorrowTime = tomorrowMap[key].orEmpty()
            val triggerToday = computeTriggerMillis(tz, nowMs, todayTime, dayOffset = 0)
            val isTomorrow: Boolean
            val triggerMillis: Long
            val displayTime: String
            if (triggerToday != null && triggerToday > nowMs + 5_000L) {
                isTomorrow = false
                triggerMillis = triggerToday
                displayTime = todayTime
            } else {
                val triggerNext = computeTriggerMillis(tz, nowMs, tomorrowTime, dayOffset = 1)
                    ?: return@mapNotNull null
                isTomorrow = true
                triggerMillis = triggerNext
                displayTime = tomorrowTime
            }
            val preMillis = if (settings.preAlertMinutes > 0) {
                val candidate = triggerMillis - settings.preAlertMinutes * 60_000L
                if (candidate > nowMs + 5_000L) candidate else null
            } else null

            ScheduledPrayerAlert(
                prayerKey = key,
                triggerAtMillis = triggerMillis,
                displayTime24 = displayTime,
                isTomorrow = isTomorrow,
                mode = settings.effectiveAlertMode(key),
                voice = settings.effectiveVoice(key),
                preAlertTriggerMillis = preMillis,
                usesExactAlarm = usesExactAlarm
            )
        }
    }

    /**
     * Schedules all 5 daily prayers (Adhan, optional Pre-Prayer 5/10/15m, and optional Iqama)
     * directly with the Android OS AlarmManager — zero background loop required!
     * Uses `setAlarmClock` for primary Adhan when Alarm Stream + Exact Alarm permission are enabled
     * so Doze / Battery Saver never delays the Adhan.
     */
    fun scheduleAll(
        context: Context,
        city: WorldCity,
        todayTimes: PrayerTimesData,
        settings: CityPrayerSettings,
        isArabic: Boolean,
        hijriDayOffset: Int = 0,
        reason: String = "manual_reschedule",
        clearActiveIqama: Boolean = true,
        scheduleTodayIqamaForPrayerKey: String? = null,
        use24Hour: Boolean = TimeDateFormatter.isDevice24Hour(context)
    ): List<ScheduledPrayerAlert> {
        ensureChannels(context)
        cancelAll(context, clearActiveIqama = clearActiveIqama)

        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = canScheduleExactAlarms(context)
        val nowMs = System.currentTimeMillis()
        val plan = buildSchedulePlan(
            city = city,
            todayTimes = todayTimes,
            settings = settings,
            nowMs = nowMs,
            hijriDayOffset = hijriDayOffset,
            usesExactAlarm = canExact
        )
        val cityName = if (isArabic) city.nameAr else city.nameEn
        var plannedSlots = 0

        val prePrayerChannel = versionedId(context, BASE_PRE_PRAYER)
        val iqamaChannel = versionedId(context, BASE_IQAMA)

        plan.forEach { entry ->
            val idx = PRAYER_KEYS.indexOf(entry.prayerKey).coerceAtLeast(0)
            val label = if (isArabic) PRAYER_NAMES_AR[entry.prayerKey] ?: entry.prayerKey
            else PRAYER_NAMES_EN[entry.prayerKey] ?: entry.prayerKey
            val channelId = channelIdFor(context, entry.mode, entry.voice, settings.useAlarmStream)
            val customUri = settings.effectiveCustomUri(entry.prayerKey)

            // 1) Independent primary prayer notification / Adhan alarm
            plannedSlots++
            scheduleSingle(
                context = context,
                alarm = alarm,
                requestCode = BASE_REQUEST_CODE + idx * 3,
                notifId = 3100 + idx,
                triggerAtMillis = entry.triggerAtMillis,
                channelId = channelId,
                title = if (isArabic) "حان الآن موعد أذان $label" else "Time for $label Prayer",
                body = "$cityName • ${TimeDateFormatter.formatTime24String(entry.displayTime24, use24Hour, isArabic)}",
                alertModeId = entry.mode.id,
                voiceId = entry.voice.id,
                customSoundUri = customUri,
                prayerKey = entry.prayerKey,
                useAlarmStream = settings.useAlarmStream,
                canExact = canExact,
                useAlarmClock = canExact && settings.useAlarmStream
            )

            // 2) Pre-prayer reminder (5 / 10 / 15 min before Adhan)
            entry.preAlertTriggerMillis?.let { preMs ->
                plannedSlots++
                scheduleSingle(
                    context = context,
                    alarm = alarm,
                    requestCode = BASE_REQUEST_CODE + idx * 3 + 1,
                    notifId = 3200 + idx,
                    triggerAtMillis = preMs,
                    channelId = prePrayerChannel,
                    title = if (isArabic) "اقترب موعد صلاة $label" else "$label Prayer Approaching",
                    body = if (isArabic) "متبقي ${settings.preAlertMinutes} دقيقة • $cityName"
                    else "${settings.preAlertMinutes} min remaining • $cityName",
                    alertModeId = PrayerAlertMode.SHORT.id,
                    voiceId = AdhanVoice.SHORT_TONE.id,
                    customSoundUri = "",
                    prayerKey = "",
                    useAlarmStream = false,
                    canExact = canExact,
                    useAlarmClock = false
                )
            }

            // 3) Optional Iqama reminder
            if (settings.iqamaEnabled) {
                val iqamaMin = settings.iqamaMinutesFor(entry.prayerKey)
                val iqamaMs = entry.triggerAtMillis + iqamaMin * 60_000L
                plannedSlots++
                scheduleSingle(
                    context = context,
                    alarm = alarm,
                    requestCode = BASE_REQUEST_CODE + idx * 3 + 2,
                    notifId = 3300 + idx,
                    triggerAtMillis = iqamaMs,
                    channelId = iqamaChannel,
                    title = if (isArabic) "موعد إقامة صلاة $label" else "$label Iqama Time",
                    body = if (isArabic) "بعد $iqamaMin دقيقة من الأذان • $cityName"
                    else "$iqamaMin min after Adhan • $cityName",
                    alertModeId = PrayerAlertMode.SHORT.id,
                    voiceId = AdhanVoice.SHORT_TONE.id,
                    customSoundUri = "",
                    prayerKey = "",
                    useAlarmStream = false,
                    canExact = canExact,
                    useAlarmClock = false
                )
            }
        }

        // Preserve/schedule today's post-Adhan Iqama on a dedicated non-clobbered slot
        if (settings.iqamaEnabled && !scheduleTodayIqamaForPrayerKey.isNullOrBlank()) {
            val idx = PRAYER_KEYS.indexOf(scheduleTodayIqamaForPrayerKey)
            if (idx >= 0) {
                val iqamaMin = settings.iqamaMinutesFor(scheduleTodayIqamaForPrayerKey)
                val iqamaMs = nowMs + iqamaMin * 60_000L
                val label = if (isArabic) PRAYER_NAMES_AR[scheduleTodayIqamaForPrayerKey] ?: scheduleTodayIqamaForPrayerKey
                else PRAYER_NAMES_EN[scheduleTodayIqamaForPrayerKey] ?: scheduleTodayIqamaForPrayerKey
                scheduleSingle(
                    context = context,
                    alarm = alarm,
                    requestCode = BASE_IQAMA_ACTIVE_CODE + idx,
                    notifId = 3400 + idx,
                    triggerAtMillis = iqamaMs,
                    channelId = iqamaChannel,
                    title = if (isArabic) "موعد إقامة صلاة $label" else "$label Iqama Time",
                    body = if (isArabic) "بعد $iqamaMin دقيقة من الأذان • $cityName"
                    else "$iqamaMin min after Adhan • $cityName",
                    alertModeId = PrayerAlertMode.SHORT.id,
                    voiceId = AdhanVoice.SHORT_TONE.id,
                    customSoundUri = "",
                    prayerKey = "",
                    useAlarmStream = false,
                    canExact = canExact,
                    useAlarmClock = false
                )
            }
        }

        val registeredCount = countActiveScheduledAlarms(context)
        PrayerDiagnostics.recordReschedule(
            context = context,
            reason = reason,
            plannedCount = plannedSlots,
            registeredCount = registeredCount,
            usedExactMode = canExact
        )
        return plan
    }

    internal fun computeTriggerMillis(tz: TimeZone, nowMs: Long, time24: String, dayOffset: Int): Long? {
        val parts = time24.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return Calendar.getInstance(tz).apply {
            timeInMillis = nowMs
            if (dayOffset > 0) add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun scheduleSingle(
        context: Context,
        alarm: AlarmManager,
        requestCode: Int,
        notifId: Int,
        triggerAtMillis: Long,
        channelId: String,
        title: String,
        body: String,
        alertModeId: String,
        voiceId: String,
        customSoundUri: String,
        prayerKey: String,
        useAlarmStream: Boolean,
        canExact: Boolean,
        useAlarmClock: Boolean = false
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("body", body)
            putExtra("channelId", channelId)
            putExtra("alertModeId", alertModeId)
            putExtra("voiceId", voiceId)
            putExtra("customSoundUri", customSoundUri)
            putExtra("prayerKey", prayerKey)
            putExtra("useAlarmStream", useAlarmStream)
            putExtra("notifId", notifId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            when {
                useAlarmClock && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP -> {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        requestCode + 1000,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarm.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pi)
                }
                canExact -> alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                else -> alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }.onFailure { err ->
            PrayerDiagnostics.recordError(context, "scheduleSingle($requestCode) fallback: ${err.message}")
            runCatching { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi) }
        }
    }
}
