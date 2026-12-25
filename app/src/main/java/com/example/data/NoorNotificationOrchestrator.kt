package com.example.data

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AdhanVoice
import com.example.model.DailyIslamicContentCatalog
import com.example.model.IslamicOccasionDetector
import com.example.model.LockScreenVisibility
import com.example.model.NotificationCategory
import com.example.model.NotificationMasterSettings
import com.example.model.NotificationTargetSection
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.UUID

data class NotificationDispatchResult(
    val delivered: Boolean,
    val status: String, // "sent" | "blocked_master" | "blocked_category" | "blocked_weekday" | "blocked_dnd" | "blocked_permission" | "duplicate_blocked" | "failed"
    val reasonMessage: String = "",
    val inboxId: String = ""
)

sealed interface DispatchGateDecision {
    data object Allowed : DispatchGateDecision
    data class Blocked(val status: String, val reasonMessage: String) : DispatchGateDecision
}

object NoorNotificationOrchestrator {
    const val EXTRA_DEEP_LINK_SECTION = "noor_deep_link_section"
    const val EXTRA_DEEP_LINK_ARG = "noor_deep_link_arg"
    const val EXTRA_INBOX_ID = "noor_inbox_id"

    private const val RC_BASE = 5000
    private const val RC_MAX_SLOTS = 96

    // Fixed slots in [RC_BASE .. RC_BASE + RC_MAX_SLOTS)
    private const val SLOT_QURAN_DAILY = 0
    private const val SLOT_QURAN_HIFZ = 1
    private const val SLOT_QURAN_AUDIO = 2
    private const val SLOT_QURAN_KHATMAH = 3
    private const val SLOT_AZKAR_MORNING = 4
    private const val SLOT_AZKAR_EVENING = 5
    private const val SLOT_AZKAR_SLEEP = 6
    private const val SLOT_AZKAR_WAKEUP = 7
    private const val SLOT_AZKAR_ISTIGHFAR = 8
    private const val SLOT_DAILY_AYAH = 9
    private const val SLOT_DAILY_HADITH = 10
    private const val SLOT_DAILY_DUA = 11
    private const val SLOT_DAILY_INSIGHT = 12
    private const val SLOT_FRIDAY_KAHF = 13
    private const val SLOT_WELCOME_MORNING = 14
    private const val SLOT_OCCASIONS_START = 20 // 20..70 reserved for upcoming Hijri occasions
    private const val SLOT_AFTER_PRAYER_DYNAMIC = 80 // 80..85 after prayer reminders

    fun evaluateDispatchGate(
        context: Context,
        settings: NotificationMasterSettings,
        category: NotificationCategory,
        isPrayerAdhan: Boolean = (category == NotificationCategory.PRAYER),
        calendarNow: Calendar = Calendar.getInstance(),
        skipPermissionCheck: Boolean = false
    ): DispatchGateDecision {
        if (!settings.masterEnabled) {
            return DispatchGateDecision.Blocked(
                status = "blocked_master",
                reasonMessage = "Master notifications switch is turned off"
            )
        }
        if (!settings.isCategoryEnabled(category)) {
            return DispatchGateDecision.Blocked(
                status = "blocked_category",
                reasonMessage = "Category ${category.id} notifications disabled by user"
            )
        }
        // Muslims pray daily; weekday schedule applies to non-prayer reminders & content
        if (!isPrayerAdhan && category != NotificationCategory.ADMIN) {
            val dow = calendarNow.get(Calendar.DAY_OF_WEEK)
            if (!settings.isWeekdayEnabled(dow)) {
                return DispatchGateDecision.Blocked(
                    status = "blocked_weekday",
                    reasonMessage = "Weekday ($dow) excluded in notification schedule"
                )
            }
        }
        val hour = calendarNow.get(Calendar.HOUR_OF_DAY)
        val minute = calendarNow.get(Calendar.MINUTE)
        if (settings.isInQuietHours(hour, minute)) {
            val overrideAllowed = isPrayerAdhan && settings.dndAllowAdhanOverride
            if (!overrideAllowed) {
                return DispatchGateDecision.Blocked(
                    status = "blocked_dnd",
                    reasonMessage = "Suppressed by Do Not Disturb quiet hours"
                )
            }
        }
        if (!skipPermissionCheck) {
            val hasPerm = PrayerAlarmScheduler.hasNotificationPermission(context)
            val osEnabled = runCatching {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }.getOrDefault(true)
            if (!hasPerm || !osEnabled) {
                return DispatchGateDecision.Blocked(
                    status = "blocked_permission",
                    reasonMessage = if (!hasPerm) "POST_NOTIFICATIONS permission not granted"
                    else "App notifications disabled in system settings"
                )
            }
        }
        return DispatchGateDecision.Allowed
    }

    fun lockScreenVisibilityCompat(visibility: LockScreenVisibility): Int = when (visibility) {
        LockScreenVisibility.PUBLIC -> NotificationCompat.VISIBILITY_PUBLIC
        LockScreenVisibility.PRIVATE -> NotificationCompat.VISIBILITY_PRIVATE
        LockScreenVisibility.SECRET -> NotificationCompat.VISIBILITY_SECRET
    }

    /**
     * Dispatches a local notification to the Android OS tray AND stores it in the persistent
     * Room Notification Center + Diagnostic Log.
     *
     * Guarantees:
     * - Duplicate keys (`dedupeKey`) are blocked cleanly when non-blank.
     * - Failed / blocked OS dispatches are NEVER recorded as `"sent"` in diagnostics.
     */
    suspend fun dispatchNotification(
        context: Context,
        title: String,
        body: String,
        category: NotificationCategory,
        targetSection: String = NotificationTargetSection.HOME.id,
        targetArg: String = "",
        imageUrl: String = "",
        source: String = "local",
        dedupeKey: String = "",
        customChannelId: String? = null,
        isPrayerAdhan: Boolean = (category == NotificationCategory.PRAYER),
        notifId: Int = ((System.currentTimeMillis() % 900_000L).toInt() + 10_000),
        recordInInboxIfSuppressedByDnd: Boolean = false,
        postSystemNotification: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
        calendarNow: Calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
    ): NotificationDispatchResult {
        val store = AppPreferencesStore(context)
        val settings = store.notificationMasterSettingsFlow.first()
        val isArabic = store.appLanguageFlow.first() == "ar"
        NoorNotificationChannels.ensureAll(context, isArabic)
        val dao = NotificationCenterDb.getInstance(context).notificationDao()

        if (dedupeKey.isNotBlank() && dao.countByDedupeKey(dedupeKey) > 0) {
            dao.insertDiagLog(
                NotificationDiagLogEntity(
                    category = category.id,
                    action = "dispatch",
                    channelId = customChannelId ?: NoorNotificationChannels.channelIdFor(category, settings.soundEnabled),
                    success = false,
                    reason = "duplicate_blocked:$dedupeKey",
                    androidApi = Build.VERSION.SDK_INT,
                    createdAtMs = nowMillis
                )
            )
            dao.trimOldDiagLogs()
            return NotificationDispatchResult(
                delivered = false,
                status = "duplicate_blocked",
                reasonMessage = "Duplicate notification suppressed ($dedupeKey)"
            )
        }

        val channelId = customChannelId ?: NoorNotificationChannels.channelIdFor(category, settings.soundEnabled)
        val gate = evaluateDispatchGate(
            context = context,
            settings = settings,
            category = category,
            isPrayerAdhan = isPrayerAdhan,
            calendarNow = calendarNow
        )

        val inboxId = if (dedupeKey.isNotBlank()) dedupeKey else "n_${nowMillis}_${UUID.randomUUID().toString().take(6)}"

        if (gate is DispatchGateDecision.Blocked) {
            if (recordInInboxIfSuppressedByDnd && (gate.status == "blocked_dnd" || gate.status == "blocked_permission")) {
                dao.upsertInbox(
                    NotificationInboxEntity(
                        id = inboxId,
                        title = title,
                        body = body,
                        category = category.id,
                        targetSection = targetSection,
                        targetArg = targetArg,
                        imageUrl = imageUrl,
                        createdAtMs = nowMillis,
                        isRead = false,
                        isImportant = false,
                        source = source,
                        dedupeKey = dedupeKey
                    )
                )
            }
            dao.insertDiagLog(
                NotificationDiagLogEntity(
                    category = category.id,
                    action = "dispatch",
                    channelId = channelId,
                    success = false,
                    reason = "${gate.status}: ${gate.reasonMessage}",
                    androidApi = Build.VERSION.SDK_INT,
                    createdAtMs = nowMillis
                )
            )
            dao.trimOldDiagLogs()
            return NotificationDispatchResult(
                delivered = false,
                status = gate.status,
                reasonMessage = gate.reasonMessage,
                inboxId = if (recordInInboxIfSuppressedByDnd) inboxId else ""
            )
        }

        var postError: Throwable? = null
        if (postSystemNotification) {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_DEEP_LINK_SECTION, targetSection)
                putExtra(EXTRA_DEEP_LINK_ARG, targetArg)
                putExtra(EXTRA_INBOX_ID, inboxId)
            }
            val pi = PendingIntent.getActivity(
                context,
                notifId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val accentArgb = runCatching {
                AppPreferencesStore(context).readSeasonAccentArgbSync()
            }.getOrDefault(0xFF0B6E4F.toInt())
            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setColor(accentArgb)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(
                    if (category == NotificationCategory.PRAYER || category == NotificationCategory.ADMIN || category == NotificationCategory.OCCASIONS) {
                        NotificationCompat.PRIORITY_HIGH
                    } else {
                        NotificationCompat.PRIORITY_DEFAULT
                    }
                )
                .setVisibility(lockScreenVisibilityCompat(settings.lockScreenVisibility()))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setSilent(!settings.soundEnabled && !isPrayerAdhan)

            if (!settings.vibrationEnabled && !isPrayerAdhan) {
                builder.setVibrate(longArrayOf(0L))
            }

            postError = runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(notifId, builder.build())
            }.exceptionOrNull()
        }

        if (postError != null) {
            val errMsg = postError.message ?: postError::class.java.simpleName
            dao.insertDiagLog(
                NotificationDiagLogEntity(
                    category = category.id,
                    action = "notify",
                    channelId = channelId,
                    success = false,
                    reason = "notify_exception: $errMsg",
                    androidApi = Build.VERSION.SDK_INT,
                    createdAtMs = nowMillis
                )
            )
            dao.trimOldDiagLogs()
            return NotificationDispatchResult(
                delivered = false,
                status = "failed",
                reasonMessage = errMsg
            )
        }

        dao.upsertInbox(
            NotificationInboxEntity(
                id = inboxId,
                title = title,
                body = body,
                category = category.id,
                targetSection = targetSection,
                targetArg = targetArg,
                imageUrl = imageUrl,
                createdAtMs = nowMillis,
                isRead = false,
                isImportant = false,
                source = source,
                dedupeKey = dedupeKey
            )
        )
        dao.insertDiagLog(
            NotificationDiagLogEntity(
                category = category.id,
                action = "dispatch",
                channelId = channelId,
                success = true,
                reason = "delivered",
                androidApi = Build.VERSION.SDK_INT,
                createdAtMs = nowMillis
            )
        )
        dao.trimOldDiagLogs()
        return NotificationDispatchResult(
            delivered = true,
            status = "sent",
            inboxId = inboxId
        )
    }

    suspend fun sendTestNotificationAndSound(
        context: Context,
        settings: NotificationMasterSettings,
        isArabic: Boolean
    ): NotificationDispatchResult {
        if (settings.soundEnabled) {
            runCatching {
                AdhanAudioPlayer.play(
                    context = context,
                    voice = AdhanVoice.SHORT_TONE,
                    useFullRecording = false,
                    useAlarmStream = false
                )
            }
        }
        val title = if (isArabic) "اختبار تنبيهات نور الهجرين" else "Noor Al-Hijrain Notification Test"
        val body = if (isArabic) {
            "صوت التنبيه والقنوات تعمل بشكل سليم${if (settings.dndEnabled) " • عدم الإزعاج مفعّل" else ""}."
        } else {
            "Notification channels & sound test succeeded${if (settings.dndEnabled) " • DND active" else ""}."
        }
        return dispatchNotification(
            context = context,
            title = title,
            body = body,
            category = NotificationCategory.DAILY_CONTENT,
            targetSection = NotificationTargetSection.NOTIFICATIONS.id,
            source = "system",
            notifId = 9991
        )
    }

    /**
     * Schedules an optional "After Prayer Azkar" alarm 18 minutes after a prayer time triggers.
     */
    suspend fun scheduleAfterPrayerAzkar(
        context: Context,
        prayerKey: String,
        delayMinutes: Int = 18
    ) {
        val store = AppPreferencesStore(context)
        val settings = store.notificationMasterSettingsFlow.first()
        if (!settings.masterEnabled || !settings.azkarEnabled || !settings.azkarAfterPrayerEnabled) return
        val isArabic = store.appLanguageFlow.first() == "ar"
        val prayerLabel = if (isArabic) {
            PrayerAlarmScheduler.PRAYER_NAMES_AR[prayerKey] ?: prayerKey
        } else {
            PrayerAlarmScheduler.PRAYER_NAMES_EN[prayerKey] ?: prayerKey
        }
        val idx = PrayerAlarmScheduler.PRAYER_KEYS.indexOf(prayerKey).coerceAtLeast(0)
        val slot = SLOT_AFTER_PRAYER_DYNAMIC + idx
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerMs = System.currentTimeMillis() + delayMinutes.coerceIn(5, 45) * 60_000L
        val title = if (isArabic) "أذكار بعد صلاة $prayerLabel" else "After-$prayerLabel Azkar"
        val body = if (isArabic) {
            "استغفر الله ثلاثاً، اللهم أنت السلام ومنك السلام، وسبّح ٣٣."
        } else {
            "Say Astaghfirullah 3x, SubhanAllah 33x, Alhamdulillah 33x, Allahu Akbar 33x."
        }
        scheduleSlot(
            context = context,
            alarm = alarm,
            slotOffset = slot,
            triggerAtMs = triggerMs,
            title = title,
            body = body,
            category = NotificationCategory.AZKAR,
            targetSection = NotificationTargetSection.AZKAR_AFTER_PRAYER.id,
            dedupeKey = "after_prayer_${prayerKey}_${LocalTimeEngine.todayIsoInTimeZone(null)}"
        )
    }

    /**
     * Completely cancels and rebuilds all local offline reminders (Quran, Azkar, Daily Content,
     * and next-14-days Islamic Occasions) using AlarmManager in the active city's timezone.
     * Safe to run on app launch, settings change, city change, reboot, or date/timezone change.
     */
    suspend fun rescheduleAllOffline(
        context: Context,
        reason: String = "manual",
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val store = AppPreferencesStore(context)
        val settings = store.notificationMasterSettingsFlow.first()
        val isArabic = store.appLanguageFlow.first() == "ar"
        val loc = store.locationFlow.first()
        val tz = LocalTimeEngine.resolveTimeZone(loc.timeZoneId)
        val hijriOffset = store.hijriDayOffsetFlow.first()

        NoorNotificationChannels.ensureAll(context, isArabic)
        cancelAllManagedAlarms(context)

        val dao = NotificationCenterDb.getInstance(context).notificationDao()
        if (!settings.masterEnabled) {
            dao.insertDiagLog(
                NotificationDiagLogEntity(
                    category = "system",
                    action = "reschedule:$reason",
                    channelId = "all",
                    success = true,
                    reason = "master_disabled_all_cancelled",
                    androidApi = Build.VERSION.SDK_INT,
                    createdAtMs = nowMillis
                )
            )
            dao.trimOldDiagLogs()
            return 0
        }

        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        var scheduledCount = 0

        fun nextDailyTrigger(hour: Int, minute: Int): Long {
            return Calendar.getInstance(tz).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMillis + 15_000L) add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
        }

        // 1. Quran reminders
        if (settings.quranEnabled) {
            if (settings.quranDailyReadingEnabled) {
                val at = nextDailyTrigger(settings.quranHour, settings.quranMinute)
                scheduleSlot(
                    context = context,
                    alarm = alarm,
                    slotOffset = SLOT_QURAN_DAILY,
                    triggerAtMs = at,
                    title = if (isArabic) "تذكير القراءة اليومي — نور الهجرين" else "Daily Quran Reading Reminder",
                    body = if (isArabic) "حان وقت وردك اليومي من كتاب الله، تابع قراءتك من آخر موضع."
                    else "Time for your daily Quran reading. Continue from your last position.",
                    category = NotificationCategory.QURAN,
                    targetSection = NotificationTargetSection.MUSHAF_RESUME.id,
                    dedupeKey = ""
                )
                scheduledCount++
            }
            if (settings.quranWirdReminderEnabled || settings.quranKhatmahReminderEnabled) {
                val khatmahHour = (settings.quranHour + 2).coerceAtMost(23)
                val at = nextDailyTrigger(khatmahHour, 0)
                scheduleSlot(
                    context = context,
                    alarm = alarm,
                    slotOffset = SLOT_QURAN_KHATMAH,
                    triggerAtMs = at,
                    title = if (isArabic) "تذكير الورد والختمة اليومية" else "Daily Wird & Khatmah Check-in",
                    body = if (isArabic) "تفقد تقدمك في خطة الختمة ولا تقطع وردك اليومي."
                    else "Check your daily Khatmah progress and keep your streak alive.",
                    category = NotificationCategory.QURAN,
                    targetSection = NotificationTargetSection.MUSHAF_RESUME.id
                )
                scheduledCount++
            }
            if (settings.quranHifzReviewEnabled) {
                val hifzDueCount = store.hifzItemsFlow.first().size
                val at = nextDailyTrigger(settings.hifzHour, settings.hifzMinute)
                scheduleSlot(
                    context = context,
                    alarm = alarm,
                    slotOffset = SLOT_QURAN_HIFZ,
                    triggerAtMs = at,
                    title = if (isArabic) "موعد مراجعة الحفظ القرآني" else "Quran Hifz & Review Reminder",
                    body = if (isArabic) {
                        if (hifzDueCount > 0) "لديك $hifzDueCount مقاطع في خطة الحفظ والمراجعة." else "راجع ما حفظت اليوم ولو ببضع آيات."
                    } else {
                        if (hifzDueCount > 0) "You have $hifzDueCount Hifz review items scheduled." else "Review your memorized verses today."
                    },
                    category = NotificationCategory.QURAN,
                    targetSection = NotificationTargetSection.HIFZ.id
                )
                scheduledCount++
            }
            if (settings.quranAudioReminderEnabled) {
                val at = nextDailyTrigger(settings.audioHour, settings.audioMinute)
                scheduleSlot(
                    context = context,
                    alarm = alarm,
                    slotOffset = SLOT_QURAN_AUDIO,
                    triggerAtMs = at,
                    title = if (isArabic) "استمع إلى تلاوة خاشعة" else "Listen to Quran Recitation",
                    body = if (isArabic) "استمتع بتلاوة القرآن الكريم مع كبار القراء." else "Listen to a soothing Quran recitation now.",
                    category = NotificationCategory.QURAN,
                    targetSection = NotificationTargetSection.AUDIO.id
                )
                scheduledCount++
            }
        }

        // 2. Azkar reminders
        if (settings.azkarEnabled) {
            if (settings.azkarMorningEnabled) {
                val at = nextDailyTrigger(settings.morningHour, settings.morningMinute)
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_AZKAR_MORNING, triggerAtMs = at,
                    title = if (isArabic) "أذكار الصباح" else "Morning Azkar",
                    body = if (isArabic) "ابدأ يومك بحفظ الله وذكره: أذكار الصباح المباركة." else "Start your morning with authentic Prophetic Azkar.",
                    category = NotificationCategory.AZKAR,
                    targetSection = NotificationTargetSection.AZKAR_MORNING.id
                )
                scheduledCount++
            }
            if (settings.azkarEveningEnabled) {
                val at = nextDailyTrigger(settings.eveningHour, settings.eveningMinute)
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_AZKAR_EVENING, triggerAtMs = at,
                    title = if (isArabic) "أذكار المساء" else "Evening Azkar",
                    body = if (isArabic) "حان وقت أذكار المساء، حصّن نفسك بالذكر والدعاء." else "Time for Evening Azkar for peace and protection.",
                    category = NotificationCategory.AZKAR,
                    targetSection = NotificationTargetSection.AZKAR_EVENING.id
                )
                scheduledCount++
            }
            if (settings.azkarSleepEnabled) {
                val at = nextDailyTrigger(settings.sleepHour, settings.sleepMinute)
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_AZKAR_SLEEP, triggerAtMs = at,
                    title = if (isArabic) "أذكار النوم" else "Sleep Azkar",
                    body = if (isArabic) "اقرأ آية الكرسي والمعوذات وأذكار النوم قبل أن تنام." else "Recite Ayat al-Kursi and bedtime Azkar before sleeping.",
                    category = NotificationCategory.AZKAR,
                    targetSection = NotificationTargetSection.AZKAR_SLEEP.id
                )
                scheduledCount++
            }
            if (settings.azkarWakeupEnabled) {
                val at = nextDailyTrigger(settings.wakeupHour, settings.wakeupMinute)
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_AZKAR_WAKEUP, triggerAtMs = at,
                    title = if (isArabic) "أذكار الاستيقاظ" else "Wake-up Azkar",
                    body = if (isArabic) "الحمد لله الذي أحيانا بعد ما أماتنا وإليه النشور." else "Praise be to Allah who gave us life after sleep.",
                    category = NotificationCategory.AZKAR,
                    targetSection = NotificationTargetSection.AZKAR_WAKEUP.id
                )
                scheduledCount++
            }
            if (settings.azkarIstighfarSalawatEnabled) {
                val intervalMs = settings.istighfarIntervalHours.coerceIn(1, 12) * 3_600_000L
                val nextAt = nowMillis + intervalMs
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_AZKAR_ISTIGHFAR, triggerAtMs = nextAt,
                    title = if (isArabic) "اذكر الله وصلِّ على نبيه ﷺ" else "Remember Allah & Send Salawat",
                    body = if (isArabic) "أستغفر الله العظيم وأتوب إليه • اللهم صلِّ وسلم على نبينا محمد ﷺ"
                    else "Astaghfirullah al-Azim • Allahumma salli wa sallim 'ala Nabiyyina Muhammad ﷺ",
                    category = NotificationCategory.AZKAR,
                    targetSection = NotificationTargetSection.AZKAR.id,
                    repeatingIntervalMs = intervalMs
                )
                scheduledCount++
            }
        }

        // 3. Daily varied content
        if (settings.dailyContentEnabled) {
            val dayOfYear = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }.get(Calendar.DAY_OF_YEAR)
            if (settings.dailyAyahEnabled) {
                val item = DailyIslamicContentCatalog.pickForDay(DailyIslamicContentCatalog.ayahs, dayOfYear)
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_DAILY_AYAH,
                    triggerAtMs = nextDailyTrigger(settings.dailyAyahHour, settings.dailyAyahMinute),
                    title = if (isArabic) item.titleAr else item.titleEn,
                    body = if (isArabic) "${item.bodyAr} (${item.sourceAr})" else "${item.bodyEn} (${item.sourceEn})",
                    category = NotificationCategory.DAILY_CONTENT,
                    targetSection = item.targetSection
                )
                scheduledCount++
            }
            if (settings.dailyHadithEnabled) {
                val item = DailyIslamicContentCatalog.pickForDay(DailyIslamicContentCatalog.authenticHadiths, dayOfYear)
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_DAILY_HADITH,
                    triggerAtMs = nextDailyTrigger(settings.dailyHadithHour, settings.dailyHadithMinute),
                    title = if (isArabic) item.titleAr else item.titleEn,
                    body = if (isArabic) "${item.bodyAr} — ${item.sourceAr}" else "${item.bodyEn} — ${item.sourceEn}",
                    category = NotificationCategory.DAILY_CONTENT,
                    targetSection = item.targetSection
                )
                scheduledCount++
            }
            if (settings.dailyDuaEnabled) {
                val item = DailyIslamicContentCatalog.pickForDay(DailyIslamicContentCatalog.duas, dayOfYear)
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_DAILY_DUA,
                    triggerAtMs = nextDailyTrigger(settings.dailyDuaHour, settings.dailyDuaMinute),
                    title = if (isArabic) item.titleAr else item.titleEn,
                    body = if (isArabic) "${item.bodyAr} (${item.sourceAr})" else "${item.bodyEn} (${item.sourceEn})",
                    category = NotificationCategory.DAILY_CONTENT,
                    targetSection = item.targetSection
                )
                scheduledCount++
            }
            if (settings.dailyInsightEnabled) {
                val item = DailyIslamicContentCatalog.pickForDay(DailyIslamicContentCatalog.insights, dayOfYear)
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_DAILY_INSIGHT,
                    triggerAtMs = nextDailyTrigger(settings.dailyInsightHour, settings.dailyInsightMinute),
                    title = if (isArabic) item.titleAr else item.titleEn,
                    body = if (isArabic) item.bodyAr else item.bodyEn,
                    category = NotificationCategory.DAILY_CONTENT,
                    targetSection = item.targetSection
                )
                scheduledCount++
            }
            if (settings.fridayKahfEnabled) {
                val kahfCal = Calendar.getInstance(tz).apply {
                    timeInMillis = nowMillis
                    set(Calendar.HOUR_OF_DAY, settings.fridayKahfHour.coerceIn(0, 23))
                    set(Calendar.MINUTE, settings.fridayKahfMinute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    while (get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY || timeInMillis <= nowMillis + 15_000L) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_FRIDAY_KAHF,
                    triggerAtMs = kahfCal.timeInMillis,
                    title = if (isArabic) "تذكير يوم الجمعة — سورة الكهف" else "Friday Reminder — Surah Al-Kahf",
                    body = if (isArabic) "نورٌ ما بين الجمعتين: لا تنسَ قراءة سورة الكهف والإكثار من الصلاة على النبي ﷺ."
                    else "Illuminate your Friday by reciting Surah Al-Kahf and sending abundant Salawat upon the Prophet ﷺ.",
                    category = NotificationCategory.DAILY_CONTENT,
                    targetSection = NotificationTargetSection.MUSHAF_KAHF.id
                )
                scheduledCount++
            }
            if (settings.morningEveningWelcomeEnabled) {
                scheduleSlot(
                    context = context, alarm = alarm, slotOffset = SLOT_WELCOME_MORNING,
                    triggerAtMs = nextDailyTrigger(8, 0),
                    title = if (isArabic) "أهلاً بك في يوم جديد مع نور الهجرين" else "Good Morning from Noor Al-Hijrain",
                    body = if (isArabic) "بارك الله في يومك؛ ابدأه بتلاوة يسيرة وذكرٍ يطمئن له قلبك."
                    else "May Allah bless your day. Start with a serene recitation and morning remembrance.",
                    category = NotificationCategory.DAILY_CONTENT,
                    targetSection = NotificationTargetSection.HOME.id
                )
                scheduledCount++
            }
        }

        // 4. Islamic Occasions over the next 14 days (computed offline via Umm al-Qura + admin hijriOffset)
        if (settings.occasionsEnabled) {
            var occasionSlot = SLOT_OCCASIONS_START
            for (dayOffset in 0..14) {
                if (occasionSlot >= SLOT_AFTER_PRAYER_DYNAMIC) break
                val dayCal = Calendar.getInstance(tz).apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, dayOffset)
                    set(Calendar.HOUR_OF_DAY, 8)
                    set(Calendar.MINUTE, 30)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (dayCal.timeInMillis <= nowMillis + 20_000L) continue
                val matches = IslamicOccasionDetector.detectForDate(dayCal, hijriOffset, settings)
                matches.forEach { occ ->
                    if (occasionSlot >= SLOT_AFTER_PRAYER_DYNAMIC) return@forEach
                    scheduleSlot(
                        context = context,
                        alarm = alarm,
                        slotOffset = occasionSlot++,
                        triggerAtMs = dayCal.timeInMillis,
                        title = if (isArabic) occ.titleAr else occ.titleEn,
                        body = if (isArabic) occ.bodyAr else occ.bodyEn,
                        category = NotificationCategory.OCCASIONS,
                        targetSection = occ.targetSection,
                        dedupeKey = occ.id
                    )
                    scheduledCount++
                }
            }
        }

        dao.insertDiagLog(
            NotificationDiagLogEntity(
                category = "system",
                action = "reschedule:$reason",
                channelId = "all",
                success = true,
                reason = "scheduled=$scheduledCount tz=${tz.id}",
                androidApi = Build.VERSION.SDK_INT,
                createdAtMs = nowMillis
            )
        )
        dao.trimOldDiagLogs()
        return scheduledCount
    }

    fun countActiveManagedAlarms(context: Context): Int {
        var count = 0
        for (slot in 0 until RC_MAX_SLOTS) {
            val pi = PendingIntent.getBroadcast(
                context,
                RC_BASE + slot,
                Intent(context, NotificationAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) count++
        }
        return count
    }

    fun cancelAllManagedAlarms(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (slot in 0 until RC_MAX_SLOTS) {
            val pi = PendingIntent.getBroadcast(
                context,
                RC_BASE + slot,
                Intent(context, NotificationAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarm.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun scheduleSlot(
        context: Context,
        alarm: AlarmManager,
        slotOffset: Int,
        triggerAtMs: Long,
        title: String,
        body: String,
        category: NotificationCategory,
        targetSection: String,
        dedupeKey: String = "",
        repeatingIntervalMs: Long = 0L
    ) {
        val requestCode = RC_BASE + slotOffset
        val intent = Intent(context, NotificationAlarmReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("body", body)
            putExtra("categoryId", category.id)
            putExtra("targetSection", targetSection)
            putExtra("dedupeKey", dedupeKey)
            putExtra("notifId", requestCode + 20_000)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            when {
                repeatingIntervalMs > 0L -> alarm.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    repeatingIntervalMs,
                    pi
                )
                PrayerAlarmScheduler.canScheduleExactAlarms(context) -> alarm.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pi
                )
                else -> alarm.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pi
                )
            }
        }.onFailure {
            runCatching { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi) }
        }
    }
}
