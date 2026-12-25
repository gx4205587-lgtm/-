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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerAlarmScheduler
import com.example.data.PrayerDiagnostics
import com.example.model.AdhanVoice
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerDiagnosticsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BackHandler { onBack() }

    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val settings by viewModel.activeCitySettings.collectAsStateWithLifecycle()
    val hijriDayOffset by viewModel.hijriDayOffset.collectAsStateWithLifecycle()

    var refreshTick by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var playingVoiceId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            PrayerAlarmScheduler.stopPreview()
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshTick++
    }

    val diag = remember(refreshTick, activeCity, settings, hijriDayOffset, nowMs / 5000L) {
        PrayerDiagnostics.collectSnapshot(
            context = context,
            city = activeCity,
            settings = settings,
            hijriDayOffset = hijriDayOffset,
            nowMs = System.currentTimeMillis()
        )
    }

    // Recompute live second-precision clock & countdown inside the card every second
    val liveCountdown = remember(nowMs, diag.todayTimes) {
        OfflinePrayerCalculator.computeNextPrayerCountdown(diag.todayTimes, nowMs)
    }
    val use24Hour = com.example.data.LocalUse24Hour.current
    val liveDeviceClock = remember(nowMs, use24Hour, isAr) {
        com.example.data.TimeDateFormatter.formatEpochTime(
            epochMs = nowMs,
            use24Hour = use24Hour,
            isArabic = isAr,
            includeSeconds = true
        )
    }

    fun openIntentSafe(intent: Intent) {
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isAr) "تشخيص الوقت والأذان" else "Time & Adhan Diagnostics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "فحص حي لإعدادات الجهاز والجدولة" else "Live device & scheduling health check",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("diagnostics_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isAr) "رجوع" else "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            nowMs = System.currentTimeMillis()
                            refreshTick++
                        },
                        modifier = Modifier.testTag("diagnostics_refresh_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = if (isAr) "تحديث" else "Refresh")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Honest Overall Status Banner
            item {
                val hasCritical = diag.criticalCount > 0
                val hasWarn = diag.warningCount > 0
                val bgColor = when {
                    hasCritical -> MaterialTheme.colorScheme.errorContainer
                    hasWarn -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val iconTint = when {
                    hasCritical -> MaterialTheme.colorScheme.error
                    hasWarn -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                }
                val statusTitle = when {
                    hasCritical -> if (isAr) "يوجد ${diag.criticalCount} مشكلة حرجة تحتاج معالجة" else "${diag.criticalCount} critical issue(s) need attention"
                    hasWarn -> if (isAr) "الفحوص الأساسية مكتملة مع ${diag.warningCount} تنبيه" else "Core checks passed with ${diag.warningCount} warning(s)"
                    else -> if (isAr) "الفحوص البرمجية الحية على هذا الجهاز مكتملة" else "Live software checks on this device passed"
                }
                val statusDesc = if (isAr) {
                    "ملاحظة صادقة: يعرض هذا التقرير حالة النظام الفعلية الآن على Android. الحالات العتادية (إعادة تشغيل الهاتف، سماع الصوت، وضع الطيران الفعلي) تحتاج اختباراً يدوياً على جهازك."
                } else {
                    "Honest note: This reflects live Android software state now. Hardware behaviors (reboot, audible speaker output, airplane radio) require on-device manual verification."
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    modifier = Modifier.fillMaxWidth().testTag("diagnostics_status_banner")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = when {
                                    hasCritical -> Icons.Filled.ErrorOutline
                                    hasWarn -> Icons.Filled.WarningAmber
                                    else -> Icons.Filled.CheckCircle
                                },
                                contentDescription = null,
                                tint = iconTint
                            )
                            Text(statusTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(statusDesc, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.refreshLocalTimeAndPrayers(context = context, forceRecalc = true)
                                    refreshTick++
                                    viewModel.showToast(if (isAr) "تمت إعادة الجدولة وتحديث التشخيص" else "Rescheduled & diagnostics refreshed")
                                },
                                modifier = Modifier.weight(1f).testTag("diagnostics_reschedule_btn")
                            ) {
                                Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "إعادة الجدولة" else "Reschedule", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    PrayerAlarmScheduler.sendTestNotification(
                                        context = context,
                                        settings = settings,
                                        prayerKey = liveCountdown.prayerKey,
                                        cityName = if (isAr) activeCity.nameAr else activeCity.nameEn,
                                        isArabic = isAr
                                    )
                                    refreshTick++
                                    viewModel.showToast(if (isAr) "تم إرسال إشعار اختبار حي" else "Sent live test alert")
                                },
                                modifier = Modifier.weight(1f).testTag("diagnostics_test_alert_btn")
                            ) {
                                Icon(Icons.Filled.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "اختبار إشعار" else "Test Alert", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // 2. Actionable Issues List (if any)
            if (diag.issues.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (isAr) "المشكلات والتنبيهات المكتشفة" else "Detected Issues & Warnings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            diag.issues.forEachIndexed { idx, issue ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(
                                                imageVector = if (issue.isCritical) Icons.Filled.ErrorOutline else Icons.Filled.WarningAmber,
                                                contentDescription = null,
                                                tint = if (issue.isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                if (isAr) issue.titleAr else issue.titleEn,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            if (isAr) issue.detailAr else issue.detailEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    when (issue.actionType) {
                                        "notif" -> TextButton(onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !diag.hasNotificationPermission) {
                                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                openIntentSafe(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                })
                                            }
                                        }) { Text(if (isAr) "فتح" else "Open") }
                                        "exact" -> TextButton(onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                openIntentSafe(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                    data = Uri.parse("package:${context.packageName}")
                                                })
                                            }
                                        }) { Text(if (isAr) "تفعيل" else "Allow") }
                                        "battery" -> TextButton(onClick = {
                                            openIntentSafe(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                        }) { Text(if (isAr) "البطارية" else "Battery") }
                                        "datetime" -> TextButton(onClick = {
                                            openIntentSafe(Intent(Settings.ACTION_DATE_SETTINGS))
                                        }) { Text(if (isAr) "الضبط" else "Adjust") }
                                    }
                                }
                                if (idx < diag.issues.lastIndex) HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // 3. Device Time, Date & Timezone Card
            item {
                DiagSectionCard(
                    title = if (isAr) "الوقت والتاريخ والمنطقة الزمنية" else "Device Time, Date & Timezone",
                    icon = Icons.Filled.AccessTime
                ) {
                    DiagRow(if (isAr) "وقت الجهاز الحالي" else "Device Clock", liveDeviceClock)
                    DiagRow(
                        if (isAr) "وقت المدينة المختارة" else "City Clock",
                        "${com.example.data.TimeDateFormatter.formatClockSnapshot(diag.clockSnapshot, use24Hour, isAr, includeSeconds = true)} (${diag.clockSnapshot.cityUtcOffsetLabel})"
                    )
                    DiagRow(
                        if (isAr) "التاريخ الميلادي" else "Gregorian Date",
                        if (isAr) diag.clockSnapshot.gregorianDisplayAr else diag.clockSnapshot.gregorianDisplayEn
                    )
                    DiagRow(
                        if (isAr) "التاريخ الهجري (أم القرى محلي)" else "Hijri Date (Local Umm al-Qura)",
                        (if (isAr) diag.clockSnapshot.hijri.formattedAr() else diag.clockSnapshot.hijri.formattedEn()) +
                            if (diag.clockSnapshot.hijri.isOffsetApplied) " (${diag.clockSnapshot.hijri.offsetDays})" else ""
                    )
                    DiagRow(if (isAr) "منطقة المدينة الزمنية" else "City Timezone", diag.clockSnapshot.cityTimeZoneId)
                    DiagRow(
                        if (isAr) "منطقة الجهاز الزمنية" else "Device Timezone",
                        "${diag.clockSnapshot.deviceTimeZoneId} (${diag.clockSnapshot.deviceUtcOffsetLabel})"
                    )
                    DiagRow(
                        if (isAr) "التوقيت الصيفي (DST)" else "Daylight Saving (DST)",
                        if (diag.clockSnapshot.isCityDstActive) (if (isAr) "مفعّل" else "Active") else (if (isAr) "غير مفعّل" else "Standard")
                    )
                    DiagRow(
                        if (isAr) "الضبط التلقائي للوقت" else "Auto Date & Time",
                        if (diag.clockSnapshot.clockHealth.autoTimeEnabled) (if (isAr) "مفعّل" else "Enabled") else (if (isAr) "متوقف" else "Disabled"),
                        isHealthy = diag.clockSnapshot.clockHealth.autoTimeEnabled
                    )
                }
            }

            // 4. City & Calculation Method Card
            item {
                DiagSectionCard(
                    title = if (isAr) "المدينة المختارة وطريقة الحساب" else "Selected City & Calculation",
                    icon = Icons.Filled.LocationCity
                ) {
                    DiagRow(
                        if (isAr) "المدينة" else "City",
                        "${if (isAr) activeCity.nameAr else activeCity.nameEn} • ${if (isAr) activeCity.countryAr else activeCity.countryEn}"
                    )
                    DiagRow(
                        if (isAr) "الإحداثيات" else "Coordinates",
                        "${"%.4f".format(java.util.Locale.US, activeCity.latitude)}, ${"%.4f".format(java.util.Locale.US, activeCity.longitude)}"
                    )
                    DiagRow(
                        if (isAr) "طريقة الحساب" else "Calculation Method",
                        if (isAr) diag.calcMethodNameAr else diag.calcMethodNameEn
                    )
                    DiagRow(
                        if (isAr) "مذهب صلاة العصر" else "Asr Madhab",
                        if (isAr) diag.madhabNameAr else diag.madhabNameEn
                    )
                    DiagRow(
                        if (isAr) "قاعدة خطوط العرض العليا" else "High-Latitude Rule",
                        if (isAr) diag.highLatNameAr else diag.highLatNameEn
                    )
                }
            }

            // 5. Upcoming Prayer Times Card
            item {
                DiagSectionCard(
                    title = if (isAr) "أوقات الصلاة القادمة" else "Upcoming Prayer Times",
                    icon = Icons.Filled.NotificationsActive
                ) {
                    val nextLabel = if (isAr) PrayerAlarmScheduler.PRAYER_NAMES_AR[liveCountdown.prayerKey] ?: liveCountdown.prayerKey
                    else PrayerAlarmScheduler.PRAYER_NAMES_EN[liveCountdown.prayerKey] ?: liveCountdown.prayerKey
                    DiagRow(
                        if (isAr) "الصلاة القادمة" else "Next Prayer",
                        "$nextLabel • ${com.example.data.TimeDateFormatter.formatTime24String(liveCountdown.prayerTime24, use24Hour, isAr)} (${liveCountdown.formattedHms})",
                        isHealthy = true
                    )
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    diag.schedulePlan.forEach { entry ->
                        val label = if (isAr) PrayerAlarmScheduler.PRAYER_NAMES_AR[entry.prayerKey] ?: entry.prayerKey
                        else PrayerAlarmScheduler.PRAYER_NAMES_EN[entry.prayerKey] ?: entry.prayerKey
                        val dayTag = if (entry.isTomorrow) (if (isAr) "غداً" else "Tomorrow") else (if (isAr) "اليوم" else "Today")
                        val preTag = if (entry.preAlertTriggerMillis != null) (if (isAr) " + قبل ${settings.preAlertMinutes}د" else " + -${settings.preAlertMinutes}m") else ""
                        DiagRow(
                            "$label ($dayTag)",
                            "${com.example.data.TimeDateFormatter.formatTime24String(entry.displayTime24, use24Hour, isAr)} • ${if (isAr) entry.voice.nameAr else entry.voice.nameEn}$preTag"
                        )
                    }
                    if (diag.schedulePlan.isEmpty()) {
                        Text(
                            if (isAr) "جميع الصلوات معطلة حالياً في الإعدادات." else "All prayer alerts are currently disabled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 6. Scheduled Alarms & Boot Receiver Telemetry Card
            item {
                DiagSectionCard(
                    title = if (isAr) "حالة الجدولة وعدد الإشعارات" else "Alarm Scheduling Telemetry",
                    icon = Icons.Filled.AlarmOn
                ) {
                    DiagRow(
                        if (isAr) "الإشعارات المسجّلة فعلياً بالنظام" else "Active OS Registered Alarms",
                        "${diag.activeOsAlarmCount} / ${diag.expectedOsAlarmCount}",
                        isHealthy = diag.activeOsAlarmCount >= diag.expectedOsAlarmCount && diag.expectedOsAlarmCount > 0
                    )
                    DiagRow(
                        if (isAr) "مستقبل إعادة التشغيل (Boot Receiver)" else "Boot Receiver Enabled",
                        if (diag.isBootReceiverRegistered) (if (isAr) "مسجّل ومفعّل" else "Registered & Enabled") else (if (isAr) "معطّل" else "Disabled"),
                        isHealthy = diag.isBootReceiverRegistered
                    )
                    DiagRow(
                        if (isAr) "آخر إعادة جدولة" else "Last Reschedule",
                        "${PrayerDiagnostics.formatTimestampShort(diag.telemetry.lastRescheduleAtMs, isAr, use24Hour)}" +
                            if (diag.telemetry.lastRescheduleReason.isNotBlank()) " (${diag.telemetry.lastRescheduleReason})" else ""
                    )
                    DiagRow(
                        if (isAr) "آخر تنبيه أذان تم تشغيله" else "Last Alarm Fired",
                        if (diag.telemetry.lastAlarmFiredAtMs > 0L) {
                            "${diag.telemetry.lastAlarmFiredPrayer} • ${PrayerDiagnostics.formatTimestampShort(diag.telemetry.lastAlarmFiredAtMs, isAr, use24Hour)}"
                        } else if (isAr) "لم يُشغّل بعد" else "Not fired yet"
                    )
                    if (diag.telemetry.lastErrorMessage.isNotBlank()) {
                        DiagRow(
                            if (isAr) "آخر خطأ" else "Last Error",
                            diag.telemetry.lastErrorMessage,
                            isHealthy = false
                        )
                        TextButton(
                            onClick = {
                                PrayerDiagnostics.clearError(context)
                                refreshTick++
                            }
                        ) { Text(if (isAr) "مسح سجل الخطأ" else "Clear Error Log") }
                    }
                }
            }

            // 7. Permissions, Battery & Connectivity Card
            item {
                DiagSectionCard(
                    title = if (isAr) "الصلاحيات والبطارية والشبكة" else "Permissions, Battery & Network",
                    icon = Icons.Filled.Security
                ) {
                    DiagRow(
                        if (isAr) "إذن الإشعارات (POST_NOTIFICATIONS)" else "POST_NOTIFICATIONS",
                        if (diag.hasNotificationPermission) (if (isAr) "ممنوح" else "Granted") else (if (isAr) "مرفوض" else "Denied"),
                        isHealthy = diag.hasNotificationPermission
                    )
                    DiagRow(
                        if (isAr) "إشعارات التطبيق في النظام" else "OS App Notifications",
                        if (diag.areAppNotificationsEnabled) (if (isAr) "مفعّلة" else "Enabled") else (if (isAr) "موقوفة" else "Blocked"),
                        isHealthy = diag.areAppNotificationsEnabled
                    )
                    DiagRow(
                        if (isAr) "إذن المنبّه الدقيق (Exact Alarm)" else "Exact Alarm Permission",
                        if (diag.canScheduleExactAlarms) (if (isAr) "مسموح" else "Allowed") else (if (isAr) "غير مسموح" else "Not Allowed"),
                        isHealthy = diag.canScheduleExactAlarms
                    )
                    DiagRow(
                        if (isAr) "وضع توفير البطارية" else "Battery Saver Mode",
                        if (diag.isPowerSaveMode) (if (isAr) "نشط" else "Active") else (if (isAr) "غير نشط" else "Inactive"),
                        isHealthy = !diag.isPowerSaveMode
                    )
                    DiagRow(
                        if (isAr) "استثناء تحسين البطارية" else "Battery Optimization Exempt",
                        if (diag.isIgnoringBatteryOptimizations) (if (isAr) "مستثنى (أفضل)" else "Exempt (Best)") else (if (isAr) "مقيّد" else "Optimized"),
                        isHealthy = diag.isIgnoringBatteryOptimizations
                    )
                    DiagRow(
                        if (isAr) "وضع الطيران" else "Airplane Mode",
                        if (diag.isAirplaneModeOn) (if (isAr) "مفعّل (يعمل محلياً)" else "ON (Works offline)") else (if (isAr) "غير مفعّل" else "OFF")
                    )
                    DiagRow(
                        if (isAr) "حالة الإنترنت" else "Internet Connectivity",
                        if (diag.isNetworkConnected) (if (isAr) "متصل" else "Online") else (if (isAr) "دون إنترنت (يعمل محلياً)" else "Offline (Local mode)")
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { openIntentSafe(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.BatterySaver, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "إعداد البطارية" else "Battery", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                openIntentSafe(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                })
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "الإشعارات" else "Notifications", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 8. Audio Files Integrity Card
            item {
                DiagSectionCard(
                    title = if (isAr) "حالة ملفات صوت الأذان" else "Adhan Audio Files Health",
                    icon = Icons.Filled.AudioFile
                ) {
                    diag.audioFiles.forEachIndexed { idx, file ->
                        val voiceObj = AdhanVoice.fromId(file.voiceId)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (file.isValidAudio) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (file.isValidAudio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        if (isAr) file.labelAr else file.labelEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    "${file.rawResName} (${file.formatLabel}) • ${if (isAr) file.detailAr else file.detailEn}" +
                                        if (!file.isCustom && !file.isNotificationLengthOk) {
                                            if (isAr) " • يتجاوز 30ث!" else " • >30s limit!"
                                        } else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (file.isValidAudio && file.isNotificationLengthOk) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                            if (!file.isCustom && file.isValidAudio) {
                                val isPlaying = playingVoiceId == file.voiceId
                                IconButton(
                                    onClick = {
                                        if (isPlaying) {
                                            PrayerAlarmScheduler.stopPreview()
                                            playingVoiceId = null
                                        } else {
                                            playingVoiceId = file.voiceId
                                            PrayerAlarmScheduler.previewVoice(context, voiceObj) {
                                                playingVoiceId = null
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = if (isAr) "معاينة" else "Preview",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (idx < diag.audioFiles.lastIndex) HorizontalDivider(Modifier.padding(vertical = 2.dp))
                    }
                }
            }

            // 9. Notification Channels Card
            if (diag.channels.isNotEmpty()) {
                item {
                    DiagSectionCard(
                        title = if (isAr) "قنوات إشعارات النظام (Android O+)" else "System Notification Channels",
                        icon = Icons.Filled.NotificationsActive
                    ) {
                        diag.channels.forEach { ch ->
                            DiagRow(
                                if (isAr) ch.labelAr else ch.labelEn,
                                when {
                                    !ch.exists -> if (isAr) "غير منشأة" else "Missing"
                                    ch.isMuted -> if (isAr) "مكتومة في النظام!" else "Muted in OS!"
                                    !ch.soundMatchesExpected -> if (isAr) "صوت غير مطابق!" else "Sound URI mismatch!"
                                    else -> if (isAr) "MP3 مربوط (أهمية ${ch.importance})" else "MP3 bound (imp ${ch.importance})"
                                },
                                isHealthy = ch.exists && !ch.isMuted && ch.soundMatchesExpected
                            )
                        }
                    }
                }
            }

            // 10. Honest Platform & Verification Scope Card
            item {
                DiagSectionCard(
                    title = if (isAr) "نطاق التحقق (Android مقابل iOS)" else "Verification Scope (Android vs iOS)",
                    icon = Icons.Filled.Info
                ) {
                    Text(
                        text = if (isAr) {
                            "• منصة Android (API ${diag.androidApiLevel}): يتم فحص الصلاحيات، Exact Alarm، Boot Receiver، ملفات الصوت المدمجة، والجدولة الحية في هذه الصفحة.\n" +
                                "• اختبارات ميدانية يلزم تنفيذها على هاتف فعلي: وضع الطيران، إغلاق التطبيق من المهام، إعادة تشغيل الهاتف فعلياً، وضع توفير البطارية، وسماع صوت الأذان من السماعة.\n" +
                                "• منصة iOS: غير متوفرة في هذا المشروع (التطبيق مطوّر بلغة Kotlin / Jetpack Compose لنظام Android فقط)، لذا لم تُختبر حدود الإشعارات المجدولة (64) أو مدة الصوت (30 ثانية) على iOS."
                        } else {
                            "• Android (API ${diag.androidApiLevel}): Permissions, Exact Alarm, Boot Receiver, bundled MP3 audio integrity, channel sound bindings, and registered AlarmManager slots are checked live here.\n" +
                                "• Manual device checks required on real hardware: airplane mode radio, force-closing the app, cold reboot, Battery Saver throttling, and audible speaker output.\n" +
                                "• iOS: Not present in this repository (native Android Kotlin/Compose project only). Notification clips are kept <=26.1s to fit iOS's 30s limit if ever ported, but iOS runtime was not tested."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun DiagSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun DiagRow(
    label: String,
    value: String,
    isHealthy: Boolean? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.48f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = when (isHealthy) {
                    true -> MaterialTheme.colorScheme.primary
                    false -> MaterialTheme.colorScheme.error
                    null -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(0.52f)
            )
        }
    }
}
