package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LocalUse24Hour
import com.example.data.NoorNotificationOrchestrator
import com.example.data.PrayerAlarmScheduler
import com.example.data.TimeDateFormatter
import com.example.model.LockScreenVisibility
import com.example.model.NotificationMasterSettings
import java.util.Calendar
import java.util.Locale

private fun formatHHmmDisplay(hour: Int, minute: Int, use24: Boolean, isArabic: Boolean): String {
    val hhmm = "%02d:%02d".format(Locale.US, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    return TimeDateFormatter.formatTime24String(hhmm, use24Hour = use24, isArabic = isArabic)
}

private fun stepTime(hour: Int, minute: Int, deltaMinutes: Int): Pair<Int, Int> {
    val total = ((hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59) + deltaMinutes) % 1440 + 1440) % 1440
    return (total / 60) to (total % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenAdhanSettings: () -> Unit,
    onOpenImsakiyah: () -> Unit,
    onOpenCenter: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BackHandler { onBack() }

    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val use24Hour = LocalUse24Hour.current

    val settings by viewModel.notificationMasterSettings.collectAsStateWithLifecycle()
    val diagLogs by viewModel.notificationDiagLogs.collectAsStateWithLifecycle()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()

    var hasNotifPerm by remember { mutableStateOf(PrayerAlarmScheduler.hasNotificationPermission(context)) }
    var osNotifEnabled by remember {
        mutableStateOf(runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(true))
    }
    var canExact by remember { mutableStateOf(PrayerAlarmScheduler.canScheduleExactAlarms(context)) }
    var activeManagedCount by remember { mutableIntStateOf(NoorNotificationOrchestrator.countActiveManagedAlarms(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = PrayerAlarmScheduler.hasNotificationPermission(context)
                osNotifEnabled = runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(true)
                canExact = PrayerAlarmScheduler.canScheduleExactAlarms(context)
                activeManagedCount = NoorNotificationOrchestrator.countActiveManagedAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPerm = granted
        osNotifEnabled = runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(granted)
        if (granted) {
            viewModel.rescheduleAllNotificationsOffline(context, reason = "permission_granted", showFeedback = true)
            activeManagedCount = NoorNotificationOrchestrator.countActiveManagedAlarms(context)
        }
    }

    fun save(updated: NotificationMasterSettings, silent: Boolean = false) {
        viewModel.updateNotificationMasterSettings(updated, context, silent = silent)
        activeManagedCount = NoorNotificationOrchestrator.countActiveManagedAlarms(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isAr) "التنبيهات والإشعارات" else "Notifications & Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${if (isAr) activeCity.nameAr else activeCity.nameEn} • " +
                                if (isAr) "$activeManagedCount تنبيه مجدول" else "$activeManagedCount active schedules",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notif_settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isAr) "رجوع" else "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onOpenCenter) {
                        Text(if (isAr) "السجل" else "Inbox")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Permission / Exact alarm banners
            if (!hasNotifPerm || !osNotifEnabled) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(
                                    if (isAr) "إذن الإشعارات غير مفعّل" else "Notification Permission Required",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text(
                                if (isAr) "اسمح للتطبيق بعرض الإشعارات حتى تصلك تنبيهات الصلاة والأذكار والمناسبات."
                                else "Allow notifications so prayer times, Azkar, and Islamic reminders can reach you.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                }
                                            )
                                        }
                                    }
                                }
                            ) {
                                Text(if (isAr) "تفعيل الإشعارات" else "Enable Notifications")
                            }
                        }
                    }
                }
            }

            if (!canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AlarmOn, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                Text(
                                    if (isAr) "تفعيل المنبهات الدقيقة (Exact Alarms)" else "Enable Exact Alarms",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                if (isAr) "يضمن هذا الإذن إطلاق الأذان والأذكار في وقتها الدقيق حتى مع إغلاق التطبيق أو وضع السكون."
                                else "Allows Adhan and daily Azkar reminders to fire on exact time even in Doze mode.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                            ) {
                                Text(if (isAr) "فتح إعدادات المنبه الدقيق" else "Grant Exact Alarm")
                            }
                        }
                    }
                }
            }

            // Master Control + Test Notification
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(
                                        if (isAr) "تشغيل نظام الإشعارات" else "Master Notifications Switch",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (isAr) "التحكم الشامل بجميع التنبيهات والمواعيد" else "Master toggle for all app reminders",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Switch(
                                checked = settings.masterEnabled,
                                onCheckedChange = { save(settings.copy(masterEnabled = it)) },
                                modifier = Modifier.testTag("notif_master_switch")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.testNotificationAndSound(context) },
                                modifier = Modifier.weight(1f).testTag("test_notification_btn")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "اختبار الإشعار والصوت" else "Test Alert & Sound", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { viewModel.rescheduleAllNotificationsOffline(context, reason = "user_manual", showFeedback = true) },
                                modifier = Modifier.weight(0.85f).testTag("reschedule_offline_btn")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "تحديث الجدولة" else "Reschedule", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 1. Prayer & Adhan Category
            item {
                NotificationSectionCard(
                    icon = Icons.Filled.Mosque,
                    title = if (isAr) "١. تنبيهات مواقيت الصلاة والأذان" else "1. Prayer Times & Adhan",
                    subtitle = if (isAr) "الأذان الكامل، التنبيه المسبق، والإقامة" else "Full Adhan voices, Fajr tone, pre-alerts",
                    checked = settings.prayerEnabled,
                    onCheckedChange = { save(settings.copy(prayerEnabled = it)) },
                    testTag = "cat_prayer_switch"
                ) {
                    OutlinedButton(
                        onClick = onOpenAdhanSettings,
                        modifier = Modifier.fillMaxWidth().testTag("notif_to_adhan_settings_btn")
                    ) {
                        Text(
                            if (isAr) "تخصيص أصوات المؤذنين، أذان الفجر، والتنبيه قبل الصلاة"
                            else "Customize Muezzin Voices, Fajr Adhan & Pre-Alerts"
                        )
                    }
                }
            }

            // 2. Quran & Khatmah Reminders
            item {
                NotificationSectionCard(
                    icon = Icons.Filled.MenuBook,
                    title = if (isAr) "٢. تنبيهات القرآن والختمة والحفظ" else "2. Quran, Khatmah & Hifz",
                    subtitle = if (isAr) "الورد اليومي، خطة الختمة، مراجعة الحفظ" else "Daily reading, Khatmah plan, Hifz & audio",
                    checked = settings.quranEnabled,
                    onCheckedChange = { save(settings.copy(quranEnabled = it)) },
                    testTag = "cat_quran_switch"
                ) {
                    ToggleWithTimeRow(
                        label = if (isAr) "تذكير القراءة اليومي" else "Daily Quran Reading",
                        checked = settings.quranDailyReadingEnabled,
                        onCheckedChange = { save(settings.copy(quranDailyReadingEnabled = it), silent = true) },
                        hour = settings.quranHour,
                        minute = settings.quranMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.quranHour, settings.quranMinute, delta)
                            save(settings.copy(quranHour = h, quranMinute = m), silent = true)
                        }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "تذكير الورد والختمة اليومية" else "Wird & Khatmah Progress Check-in",
                        checked = settings.quranWirdReminderEnabled || settings.quranKhatmahReminderEnabled,
                        onCheckedChange = {
                            save(settings.copy(quranWirdReminderEnabled = it, quranKhatmahReminderEnabled = it), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "تذكير مراجعة الحفظ" else "Hifz Review Reminder",
                        checked = settings.quranHifzReviewEnabled,
                        onCheckedChange = { save(settings.copy(quranHifzReviewEnabled = it), silent = true) },
                        hour = settings.hifzHour,
                        minute = settings.hifzMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.hifzHour, settings.hifzMinute, delta)
                            save(settings.copy(hifzHour = h, hifzMinute = m), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "تذكير الاستماع للتلاوة" else "Quran Listening Reminder",
                        checked = settings.quranAudioReminderEnabled,
                        onCheckedChange = { save(settings.copy(quranAudioReminderEnabled = it), silent = true) },
                        hour = settings.audioHour,
                        minute = settings.audioMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.audioHour, settings.audioMinute, delta)
                            save(settings.copy(audioHour = h, audioMinute = m), silent = true)
                        }
                    )
                }
            }

            // 3. Azkar & Dhikr
            item {
                NotificationSectionCard(
                    icon = Icons.Filled.AutoAwesome,
                    title = if (isAr) "٣. تنبيهات الأذكار والذكر اليومي" else "3. Azkar & Dhikr Reminders",
                    subtitle = if (isAr) "الصباح، المساء، النوم، الاستيقاظ، بعد الصلاة، الاستغفار" else "Morning, Evening, Sleep, Wake-up, After-Prayer & Istighfar",
                    checked = settings.azkarEnabled,
                    onCheckedChange = { save(settings.copy(azkarEnabled = it)) },
                    testTag = "cat_azkar_switch"
                ) {
                    ToggleWithTimeRow(
                        label = if (isAr) "أذكار الصباح" else "Morning Azkar",
                        checked = settings.azkarMorningEnabled,
                        onCheckedChange = { save(settings.copy(azkarMorningEnabled = it), silent = true) },
                        hour = settings.morningHour,
                        minute = settings.morningMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.morningHour, settings.morningMinute, delta)
                            save(settings.copy(morningHour = h, morningMinute = m), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "أذكار المساء" else "Evening Azkar",
                        checked = settings.azkarEveningEnabled,
                        onCheckedChange = { save(settings.copy(azkarEveningEnabled = it), silent = true) },
                        hour = settings.eveningHour,
                        minute = settings.eveningMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.eveningHour, settings.eveningMinute, delta)
                            save(settings.copy(eveningHour = h, eveningMinute = m), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "أذكار النوم" else "Sleep Azkar",
                        checked = settings.azkarSleepEnabled,
                        onCheckedChange = { save(settings.copy(azkarSleepEnabled = it), silent = true) },
                        hour = settings.sleepHour,
                        minute = settings.sleepMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.sleepHour, settings.sleepMinute, delta)
                            save(settings.copy(sleepHour = h, sleepMinute = m), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "أذكار الاستيقاظ" else "Wake-up Azkar",
                        checked = settings.azkarWakeupEnabled,
                        onCheckedChange = { save(settings.copy(azkarWakeupEnabled = it), silent = true) },
                        hour = settings.wakeupHour,
                        minute = settings.wakeupMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.wakeupHour, settings.wakeupMinute, delta)
                            save(settings.copy(wakeupHour = h, wakeupMinute = m), silent = true)
                        }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "تذكير أذكار بعد الصلاة" else "After-Prayer Azkar Reminder",
                        checked = settings.azkarAfterPrayerEnabled,
                        onCheckedChange = { save(settings.copy(azkarAfterPrayerEnabled = it), silent = true) }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "تذكير دوري بالاستغفار والصلاة على النبي ﷺ" else "Periodic Istighfar & Salawat",
                        checked = settings.azkarIstighfarSalawatEnabled,
                        onCheckedChange = { save(settings.copy(azkarIstighfarSalawatEnabled = it), silent = true) }
                    )
                    if (settings.azkarIstighfarSalawatEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isAr) "كل:" else "Every:", style = MaterialTheme.typography.labelSmall)
                            listOf(1, 2, 3, 4, 6).forEach { hrs ->
                                FilterChip(
                                    selected = settings.istighfarIntervalHours == hrs,
                                    onClick = { save(settings.copy(istighfarIntervalHours = hrs), silent = true) },
                                    label = { Text(if (isAr) "$hrs س" else "${hrs}h") }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Islamic Occasions
            item {
                NotificationSectionCard(
                    icon = Icons.Filled.CalendarMonth,
                    title = if (isAr) "٤. المناسبات الإسلامية والمواسم" else "4. Islamic Occasions",
                    subtitle = if (isAr) "رمضان، الأعياد، عرفة وعاشوراء، الأيام البيض، الإثنين والخميس" else "Ramadan, Eids, Arafah, Ashura, White Days, Mon/Thu",
                    checked = settings.occasionsEnabled,
                    onCheckedChange = { save(settings.copy(occasionsEnabled = it)) },
                    testTag = "cat_occasions_switch"
                ) {
                    SimpleToggleRow(
                        label = if (isAr) "رمضان والعشر الأواخر" else "Ramadan & Last 10 Nights",
                        checked = settings.occasionRamadanEnabled,
                        onCheckedChange = { save(settings.copy(occasionRamadanEnabled = it), silent = true) }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "عيد الفطر وعيد الأضحى" else "Eid al-Fitr & Eid al-Adha",
                        checked = settings.occasionEidsEnabled,
                        onCheckedChange = { save(settings.copy(occasionEidsEnabled = it), silent = true) }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "يوم عرفة وعاشوراء وتاسوعاء" else "Day of Arafah, Ashura & Tasu'a",
                        checked = settings.occasionArafahAshuraEnabled,
                        onCheckedChange = { save(settings.copy(occasionArafahAshuraEnabled = it), silent = true) }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "الأيام البيض (١٣، ١٤، ١٥ هجري)" else "White Days (13, 14, 15 Hijri)",
                        checked = settings.occasionWhiteDaysEnabled,
                        onCheckedChange = { save(settings.copy(occasionWhiteDaysEnabled = it), silent = true) }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "صيام الإثنين والخميس" else "Monday & Thursday Fasting",
                        checked = settings.occasionMonThuEnabled,
                        onCheckedChange = { save(settings.copy(occasionMonThuEnabled = it), silent = true) }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "غرة كل شهر هجري" else "Start of Each Hijri Month",
                        checked = settings.occasionHijriMonthStartEnabled,
                        onCheckedChange = { save(settings.copy(occasionHijriMonthStartEnabled = it), silent = true) }
                    )
                    OutlinedButton(onClick = onOpenImsakiyah, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isAr) "إعدادات تنبيهات السحور والإمساك والإفطار" else "Configure Suhoor, Imsak & Iftar Alerts")
                    }
                }
            }

            // 5. Daily Varied Content & Admin Broadcasts
            item {
                NotificationSectionCard(
                    icon = Icons.Filled.WbSunny,
                    title = if (isAr) "٥. النفحات والمحتوى اليومي المتجدد" else "5. Daily Varied Content",
                    subtitle = if (isAr) "آية اليوم، حديث صحيح، دعاء، فائدة قرآنية، سورة الكهف يوم الجمعة" else "Ayah, Sahih Hadith, Dua, Insight, Friday Al-Kahf",
                    checked = settings.dailyContentEnabled,
                    onCheckedChange = { save(settings.copy(dailyContentEnabled = it)) },
                    testTag = "cat_daily_switch"
                ) {
                    ToggleWithTimeRow(
                        label = if (isAr) "آية اليوم" else "Ayah of the Day",
                        checked = settings.dailyAyahEnabled,
                        onCheckedChange = { save(settings.copy(dailyAyahEnabled = it), silent = true) },
                        hour = settings.dailyAyahHour,
                        minute = settings.dailyAyahMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.dailyAyahHour, settings.dailyAyahMinute, delta)
                            save(settings.copy(dailyAyahHour = h, dailyAyahMinute = m), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "حديث اليوم (البخاري ومسلم)" else "Hadith of the Day (Bukhari/Muslim)",
                        checked = settings.dailyHadithEnabled,
                        onCheckedChange = { save(settings.copy(dailyHadithEnabled = it), silent = true) },
                        hour = settings.dailyHadithHour,
                        minute = settings.dailyHadithMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.dailyHadithHour, settings.dailyHadithMinute, delta)
                            save(settings.copy(dailyHadithHour = h, dailyHadithMinute = m), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "دعاء اليوم المأثور" else "Daily Prophetic Dua",
                        checked = settings.dailyDuaEnabled,
                        onCheckedChange = { save(settings.copy(dailyDuaEnabled = it), silent = true) },
                        hour = settings.dailyDuaHour,
                        minute = settings.dailyDuaMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.dailyDuaHour, settings.dailyDuaMinute, delta)
                            save(settings.copy(dailyDuaHour = h, dailyDuaMinute = m), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "فائدة وتدبر قرآني" else "Quranic Insight",
                        checked = settings.dailyInsightEnabled,
                        onCheckedChange = { save(settings.copy(dailyInsightEnabled = it), silent = true) },
                        hour = settings.dailyInsightHour,
                        minute = settings.dailyInsightMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.dailyInsightHour, settings.dailyInsightMinute, delta)
                            save(settings.copy(dailyInsightHour = h, dailyInsightMinute = m), silent = true)
                        }
                    )
                    ToggleWithTimeRow(
                        label = if (isAr) "تذكير سورة الكهف (يوم الجمعة)" else "Friday Surah Al-Kahf Reminder",
                        checked = settings.fridayKahfEnabled,
                        onCheckedChange = { save(settings.copy(fridayKahfEnabled = it), silent = true) },
                        hour = settings.fridayKahfHour,
                        minute = settings.fridayKahfMinute,
                        use24Hour = use24Hour,
                        isArabic = isAr,
                        onStepTime = { delta ->
                            val (h, m) = stepTime(settings.fridayKahfHour, settings.fridayKahfMinute, delta)
                            save(settings.copy(fridayKahfHour = h, fridayKahfMinute = m), silent = true)
                        }
                    )
                    SimpleToggleRow(
                        label = if (isAr) "رسالة ترحيب صباحية" else "Morning Welcome Message",
                        checked = settings.morningEveningWelcomeEnabled,
                        onCheckedChange = { save(settings.copy(morningEveningWelcomeEnabled = it), silent = true) }
                    )
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(if (isAr) "استلام إشعارات الإدارة والتعاميم" else "Receive Admin Announcements", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = settings.adminBroadcastsEnabled,
                            onCheckedChange = { save(settings.copy(adminBroadcastsEnabled = it), silent = true) }
                        )
                    }
                }
            }

            // 5b. Weather Alerts
            item {
                NotificationSectionCard(
                    icon = Icons.Filled.Thunderstorm,
                    title = if (isAr) "تنبيهات الطقس والأحوال الجوية" else "Weather & Storm Alerts",
                    subtitle = if (isAr) "تنبيهات الأمطار الغزيرة والعواصف والرياح الشديدة والموجات الحارة للمدن المتابعة"
                    else "Alerts for heavy rain, storms, strong winds & heatwaves in followed cities",
                    checked = settings.weatherAlertsEnabled,
                    onCheckedChange = { save(settings.copy(weatherAlertsEnabled = it)) },
                    testTag = "cat_weather_switch"
                ) {
                    Text(
                        if (isAr) "تُرسل الإشعارات فوراً عند استلام تحديثات حية من الرصد الجوي أو تنبيهات الإدارة غير المنتهية."
                        else "Dispatched only on verified live forecasts or active non-expired advisories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 6. Schedule, Sound, Vibration, Lockscreen & Do Not Disturb
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                if (isAr) "٦. عدم الإزعاج، الصوت، الأيام، وشاشة القفل" else "6. Quiet Hours, Sound, Days & Lock Screen",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(if (isAr) "صوت التنبيهات" else "Notification Sound")
                            }
                            Switch(
                                checked = settings.soundEnabled,
                                onCheckedChange = { save(settings.copy(soundEnabled = it), silent = true) },
                                modifier = Modifier.testTag("notif_sound_switch")
                            )
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Vibration, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(if (isAr) "الاهتزاز" else "Vibration")
                            }
                            Switch(
                                checked = settings.vibrationEnabled,
                                onCheckedChange = { save(settings.copy(vibrationEnabled = it), silent = true) }
                            )
                        }

                        Text(
                            if (isAr) "الخصوصية في شاشة القفل:" else "Lock Screen Visibility:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LockScreenVisibility.entries.forEach { vis ->
                                FilterChip(
                                    selected = settings.lockScreenVisibilityId == vis.id,
                                    onClick = { save(settings.copy(lockScreenVisibilityId = vis.id), silent = true) },
                                    label = { Text(if (isAr) vis.labelAr else vis.labelEn, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        HorizontalDivider()

                        // Do Not Disturb / Quiet Hours
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (isAr) "وضع عدم الإزعاج (أوقات الهدوء)" else "Do Not Disturb (Quiet Hours)", fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (isAr) "منع التنبيهات غير العاجلة أثناء النوم أو الراحة"
                                    else "Pause non-Adhan alerts during quiet hours",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.dndEnabled,
                                onCheckedChange = { save(settings.copy(dndEnabled = it), silent = true) },
                                modifier = Modifier.testTag("notif_dnd_switch")
                            )
                        }

                        if (settings.dndEnabled) {
                            TimeStepperRow(
                                label = if (isAr) "بداية الهدوء" else "Quiet Start",
                                hour = settings.dndStartHour,
                                minute = settings.dndStartMinute,
                                use24Hour = use24Hour,
                                isArabic = isAr,
                                onStep = { delta ->
                                    val (h, m) = stepTime(settings.dndStartHour, settings.dndStartMinute, delta)
                                    save(settings.copy(dndStartHour = h, dndStartMinute = m), silent = true)
                                }
                            )
                            TimeStepperRow(
                                label = if (isAr) "نهاية الهدوء" else "Quiet End",
                                hour = settings.dndEndHour,
                                minute = settings.dndEndMinute,
                                use24Hour = use24Hour,
                                isArabic = isAr,
                                onStep = { delta ->
                                    val (h, m) = stepTime(settings.dndEndHour, settings.dndEndMinute, delta)
                                    save(settings.copy(dndEndHour = h, dndEndMinute = m), silent = true)
                                }
                            )
                            SimpleToggleRow(
                                label = if (isAr) "استثناء الأذان من وضع عدم الإزعاج" else "Allow Prayer Adhan During Quiet Hours",
                                checked = settings.dndAllowAdhanOverride,
                                onCheckedChange = { save(settings.copy(dndAllowAdhanOverride = it), silent = true) }
                            )
                        }

                        HorizontalDivider()

                        // Active weekdays
                        Text(
                            if (isAr) "أيام تفعيل التذكيرات الأسبوعية:" else "Active Reminder Days:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val days = listOf(
                                Calendar.SATURDAY to (if (isAr) "سبت" else "Sat"),
                                Calendar.SUNDAY to (if (isAr) "أحد" else "Sun"),
                                Calendar.MONDAY to (if (isAr) "إثنين" else "Mon"),
                                Calendar.TUESDAY to (if (isAr) "ثلاثاء" else "Tue"),
                                Calendar.WEDNESDAY to (if (isAr) "أربعاء" else "Wed"),
                                Calendar.THURSDAY to (if (isAr) "خميس" else "Thu"),
                                Calendar.FRIDAY to (if (isAr) "جمعة" else "Fri")
                            )
                            days.forEach { (dow, label) ->
                                val selected = dow in settings.activeWeekdays
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) settings.activeWeekdays - dow
                                        else (settings.activeWeekdays + dow).distinct().sorted()
                                        save(settings.copy(activeWeekdays = next), silent = true)
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            // Recent Delivery Diagnostics
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isAr) "سجل تشخيص الإشعارات الأخير (${diagLogs.size})" else "Recent Notification Diagnostics (${diagLogs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (diagLogs.isEmpty()) {
                            Text(
                                if (isAr) "لم يتم تسجيل أحداث إرسال أو جدولة بعد." else "No diagnostic entries yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            diagLogs.take(10).forEach { log ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (log.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                        contentDescription = if (log.success) "Success" else "Failed",
                                        tint = if (log.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${log.category} • ${log.action} • ${log.reason} (API ${log.androidApi})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(testTag)
                )
            }
            if (checked) {
                HorizontalDivider()
                content()
            }
        }
    }
}

@Composable
private fun SimpleToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ToggleWithTimeRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    hour: Int,
    minute: Int,
    use24Hour: Boolean,
    isArabic: Boolean,
    onStepTime: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
        if (checked) {
            TimeStepperRow(
                label = if (isArabic) "الوقت:" else "Time:",
                hour = hour,
                minute = minute,
                use24Hour = use24Hour,
                isArabic = isArabic,
                onStep = onStepTime
            )
        }
    }
}

@Composable
private fun TimeStepperRow(
    label: String,
    hour: Int,
    minute: Int,
    use24Hour: Boolean,
    isArabic: Boolean,
    onStep: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = formatHHmmDisplay(hour, minute, use24Hour, isArabic),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onStep(-15) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("-15m", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { onStep(15) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("+15m", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
