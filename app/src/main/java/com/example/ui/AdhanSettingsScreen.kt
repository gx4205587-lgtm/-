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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdhanAudioPlayer
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerAlarmScheduler
import com.example.model.AdhanVoice
import com.example.model.CityPrayerSettings
import com.example.model.PrayerAlertMode
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhanSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BackHandler { onBack() }

    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val settings by viewModel.activeCitySettings.collectAsStateWithLifecycle()
    val prayerUi by viewModel.prayerTimesState.collectAsStateWithLifecycle()
    val hijriDayOffset by viewModel.hijriDayOffset.collectAsStateWithLifecycle()
    val appConfigUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val appConfig = (appConfigUi as? UiState.Success)?.data
    val ackVersion by viewModel.ackAdminAdhanVersion.collectAsStateWithLifecycle()
    val hasPendingAdminDefaults = appConfig != null &&
        appConfig.adhanAudioCatalogVersion > 1L &&
        appConfig.adhanAudioCatalogVersion > ackVersion

    val playerState by AdhanAudioPlayer.state.collectAsStateWithLifecycle()
    val loadedAssetCounts = remember(context) {
        AdhanAudioPlayer.countLoadableAssets(context, includeFullRecordings = true)
    }
    var playerVoiceId by remember(settings.adhanVoiceId) {
        mutableStateOf(
            if (settings.adhanVoiceId == AdhanVoice.CUSTOM.id) AdhanVoice.MAKKAH.id
            else settings.adhanVoiceId
        )
    }
    var playerUseFull by remember { mutableStateOf(true) }
    var streamVolTick by remember { mutableIntStateOf(0) }
    val streamVolumePair = remember(context, settings.useAlarmStream, streamVolTick, playerState.lastTestResult) {
        AdhanAudioPlayer.inspectStreamVolume(context, settings.useAlarmStream)
    }

    var hasNotifPerm by remember { mutableStateOf(PrayerAlarmScheduler.hasNotificationPermission(context)) }
    var canExact by remember { mutableStateOf(PrayerAlarmScheduler.canScheduleExactAlarms(context)) }
    var playingPreviewKey by remember { mutableStateOf<String?>(null) }

    // Refresh permission and volume states when returning from Android system settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = PrayerAlarmScheduler.hasNotificationPermission(context)
                canExact = PrayerAlarmScheduler.canScheduleExactAlarms(context)
                streamVolTick++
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
    ) { granted ->
        hasNotifPerm = granted
        if (granted) {
            viewModel.refreshLocalTimeAndPrayers(context = context, forceRecalc = true)
            viewModel.showToast(if (isAr) "تم تفعيل إذن الإشعارات وجدولة الأذان" else "Notification permission granted & Adhan scheduled")
        }
    }

    val customAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.updateCitySettings(
                activeCity.id,
                settings.copy(adhanVoiceId = AdhanVoice.CUSTOM.id, customSoundUri = uri.toString()),
                context
            )
            viewModel.showToast(if (isAr) "تم حفظ ملف الأذان المخصص محلياً" else "Custom Adhan audio saved locally")
        }
    }

    val customFajrAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.updateCitySettings(
                activeCity.id,
                settings.copy(
                    useSeparateFajrSound = true,
                    fajrVoiceId = AdhanVoice.CUSTOM.id,
                    customFajrSoundUri = uri.toString()
                ),
                context
            )
            viewModel.showToast(if (isAr) "تم حفظ ملف أذان الفجر المخصص محلياً" else "Custom Fajr Adhan saved locally")
        }
    }

    fun updateSettings(next: CityPrayerSettings) {
        viewModel.updateCitySettings(activeCity.id, next, context)
    }

    fun togglePreview(key: String, voice: AdhanVoice, customUri: String) {
        if (playingPreviewKey == key) {
            PrayerAlarmScheduler.stopPreview()
            playingPreviewKey = null
        } else {
            playingPreviewKey = key
            PrayerAlarmScheduler.previewVoice(context, voice, customUri) {
                playingPreviewKey = null
            }
        }
    }

    val todayTimes = (prayerUi as? UiState.Success)?.data
    val schedulePlan = remember(activeCity, todayTimes, settings, hijriDayOffset, canExact) {
        if (todayTimes != null) {
            PrayerAlarmScheduler.buildSchedulePlan(
                city = activeCity,
                todayTimes = todayTimes,
                settings = settings,
                nowMs = System.currentTimeMillis(),
                hijriDayOffset = hijriDayOffset,
                usesExactAlarm = canExact
            )
        } else emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isAr) "إعدادات الأذان والتنبيهات" else "Adhan & Alerts Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${if (isAr) activeCity.nameAr else activeCity.nameEn} • ${activeCity.timeZoneId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("adhan_settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isAr) "رجوع" else "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onOpenNotificationSettings) {
                        Text(if (isAr) "كل التنبيهات" else "All Alerts")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 0. Optional Consent Card for Admin-Published Adhan Defaults (never auto-overrides user choices!)
            if (hasPendingAdminDefaults && appConfig != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier.fillMaxWidth().testTag("adhan_admin_defaults_consent_card")
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (isAr) "تحديث اختياري لإعدادات الأذان الافتراضية (v${appConfig.adhanAudioCatalogVersion})"
                                else "Optional Default Adhan Update (v${appConfig.adhanAudioCatalogVersion})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (isAr) "لم يتم تغيير إعداداتك الشخصية تلقائياً. يمكنك تطبيق الافتراضيات الجديدة أو الاحتفاظ باختياراتك الحالية."
                                else "Your personal choices were not changed automatically. Apply the new defaults or keep your local settings.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.applyAdminAdhanDefaultsWithConsent(context) },
                                    modifier = Modifier.weight(1f).testTag("adhan_apply_admin_defaults_btn")
                                ) {
                                    Text(if (isAr) "تطبيق الافتراضيات" else "Apply Defaults", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.dismissAdminAdhanDefaultsUpdate() },
                                    modifier = Modifier.weight(1f).testTag("adhan_keep_local_btn")
                                ) {
                                    Text(if (isAr) "الاحتفاظ بإعداداتي" else "Keep Mine", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // 1. Offline Status & OS Permissions Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().testTag("adhan_permissions_card")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AlarmOn, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                if (isAr) "جدولة محلية دقيقة دون إنترنت" else "Exact Offline OS Scheduling",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            if (isAr) "تُجدول التنبيهات مباشرة داخل نظام Android ولا تعتمد على الإنترنت أو Firebase أو تشغيل التطبيق في الخلفية."
                            else "Alerts are scheduled natively with Android AlarmManager — zero internet, Firebase, or background loop required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Notification permission row
                        PermissionStatusRow(
                            label = if (isAr) "إذن الإشعارات (POST_NOTIFICATIONS)" else "Notifications Permission",
                            granted = hasNotifPerm,
                            isArabic = isAr,
                            onAction = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            buttonTag = "request_notif_perm_btn"
                        )

                        // Exact alarm permission row
                        PermissionStatusRow(
                            label = if (isAr) "التنبيهات الدقيقة (Exact Alarms)" else "Exact Alarms Permission",
                            granted = canExact,
                            isArabic = isAr,
                            onAction = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }.onFailure {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            })
                                        }
                                    }
                                }
                            },
                            buttonTag = "request_exact_alarm_btn"
                        )
                    }
                }
            }

            // 1.5 Standalone Offline Adhan Audio Player & Live Audio Integrity Test
            item {
                val playerVoice = AdhanVoice.fromId(playerVoiceId)
                val (loadedOk, loadedTotal) = loadedAssetCounts
                val (sysVol, sysMaxVol) = streamVolumePair
                val progress = if (playerState.durationMs > 0) {
                    (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val isPlayerBusyWithSelected = playerState.isPlaying && playerState.activeVoiceId == playerVoice.id

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().testTag("adhan_standalone_player_card")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.GraphicEq, null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    if (isAr) "مشغّل الأذان المحلي (MP3)" else "Standalone Adhan Player (MP3)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (loadedOk == loadedTotal) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = "$loadedOk/$loadedTotal MP3",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (loadedOk == loadedTotal) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Muezzin quick selector
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                AdhanVoice.MAKKAH to (if (isAr) "مكة" else "Makkah"),
                                AdhanVoice.MADINAH to (if (isAr) "المدينة" else "Madinah"),
                                AdhanVoice.ALAFASY to (if (isAr) "الجمعة" else "Friday"),
                                AdhanVoice.FAJR_SPECIAL to (if (isAr) "الفجر" else "Fajr")
                            ).forEach { (v, shortLabel) ->
                                FilterChip(
                                    selected = playerVoiceId == v.id,
                                    onClick = { playerVoiceId = v.id },
                                    label = { Text(shortLabel, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("player_voice_${v.id}")
                                )
                            }
                        }

                        // Full Adhan vs 26s Notification Clip toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = playerUseFull,
                                onClick = { playerUseFull = true },
                                label = { Text(if (isAr) "الأذان الكامل" else "Full Adhan", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f).testTag("player_mode_full")
                            )
                            FilterChip(
                                selected = !playerUseFull,
                                onClick = { playerUseFull = false },
                                label = { Text(if (isAr) "مقطع الإشعار (26ث)" else "Alert Clip (26s)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f).testTag("player_mode_clip")
                            )
                        }

                        // Live progress bar & timer
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    formatDurationMs(playerState.positionMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (playerState.durationMs > 0) formatDurationMs(playerState.durationMs)
                                    else if (playerUseFull) (if (isAr) "تسجيل كامل" else "Full recording")
                                    else "00:${playerVoice.clipDurationSec.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Volume slider within device system limits
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (isAr) "مستوى صوت المشغّل (${(playerState.volumeFraction * 100).toInt()}%)"
                                    else "Player Volume (${(playerState.volumeFraction * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                val streamLabel = if (settings.useAlarmStream) {
                                    if (isAr) "المنبّه" else "Alarm"
                                } else {
                                    if (isAr) "الوسائط" else "Media"
                                }
                                Text(
                                    text = "$streamLabel: $sysVol/$sysMaxVol",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sysVol == 0) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = playerState.volumeFraction,
                                onValueChange = { AdhanAudioPlayer.setVolume(it) },
                                valueRange = 0f..1f,
                                modifier = Modifier.fillMaxWidth().testTag("adhan_player_volume_slider")
                            )
                        }

                        // Play / Stop + Real Audio Test buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (playerState.isPlaying) {
                                        AdhanAudioPlayer.stop()
                                        playingPreviewKey = null
                                    } else {
                                        playingPreviewKey = null
                                        AdhanAudioPlayer.play(
                                            context = context,
                                            voice = playerVoice,
                                            useFullRecording = playerUseFull,
                                            useAlarmStream = settings.useAlarmStream,
                                            customSoundUri = settings.customSoundUri,
                                            onError = { err ->
                                                viewModel.showToast(
                                                    if (isAr) "فشل تشغيل الأذان: $err" else "Playback failed: $err"
                                                )
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("adhan_player_play_stop_btn")
                            ) {
                                Icon(
                                    imageVector = if (isPlayerBusyWithSelected) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (playerState.isPlaying) (if (isAr) "إيقاف" else "Stop")
                                    else (if (isAr) "تشغيل" else "Play")
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    streamVolTick++
                                    AdhanAudioPlayer.testSound(
                                        context = context,
                                        voice = playerVoice,
                                        useFullRecording = false,
                                        useAlarmStream = settings.useAlarmStream,
                                        customSoundUri = settings.customSoundUri,
                                        isArabic = isAr
                                    )
                                },
                                modifier = Modifier.weight(1.25f).testTag("adhan_real_audio_test_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isAr) "اختبار صوت الأذان" else "Test Real Audio",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        // Real diagnostic result card (Pass / Muted Warning / Fail)
                        playerState.lastTestResult?.let { res ->
                            val container = when {
                                !res.success && !res.isWarningOnly -> MaterialTheme.colorScheme.errorContainer
                                res.isWarningOnly -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                            val tint = when {
                                !res.success && !res.isWarningOnly -> MaterialTheme.colorScheme.error
                                res.isWarningOnly -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = container,
                                modifier = Modifier.fillMaxWidth().testTag("adhan_real_test_result_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            !res.success && !res.isWarningOnly -> Icons.Filled.ErrorOutline
                                            res.isWarningOnly -> Icons.Filled.WarningAmber
                                            else -> Icons.Filled.CheckCircle
                                        },
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (isAr) res.messageAr else res.messageEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = res.fileName,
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

            // 2. Global Alert Mode + Alarm Audio Stream
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                if (isAr) "نمط التنبيه الافتراضي" else "Default Alert Mode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PrayerAlertMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.alertModeId == mode.id,
                                    onClick = { updateSettings(settings.copy(alertModeId = mode.id)) },
                                    label = { Text(if (isAr) mode.nameAr else mode.nameEn) },
                                    modifier = Modifier.testTag("adhan_mode_${mode.id}")
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isAr) "استخدام قناة صوت المنبّه" else "Use Alarm Audio Channel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    if (isAr) "يساعد على سماع الأذان حتى عند خفض صوت الإشعارات"
                                    else "Helps keep Adhan audible when notification volume is low",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.useAlarmStream,
                                onCheckedChange = { updateSettings(settings.copy(useAlarmStream = it)) },
                                modifier = Modifier.testTag("adhan_alarm_stream_switch")
                            )
                        }
                    }
                }
            }

            // 3. Muezzin / Built-in Local Voice Picker
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isAr) "اختيار صوت الأذان / المؤذن (محلي دون إنترنت)" else "Adhan Voice / Tone (Offline Local)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "يتضمن التطبيق تسجيلات MP3 حقيقية للأذان تعمل دون إنترنت (مقاطع ≤26 ثانية للإشعارات + تسجيلات كاملة داخل المشغّل)، مع دعم ملف أذان مخصص من جهازك."
                            else "Bundled with real offline MP3 Adhan recordings (<=26s alert clips + full recordings in the player), plus custom local audio file support.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AdhanVoice.standardVoices.forEach { voice ->
                            val selected = settings.adhanVoiceId == voice.id
                            val previewKey = "std_${voice.id}"
                            VoiceSelectionRow(
                                label = if (isAr) voice.nameAr else voice.nameEn,
                                selected = selected,
                                isPlaying = playingPreviewKey == previewKey,
                                isCustom = voice == AdhanVoice.CUSTOM,
                                hasCustomFile = settings.customSoundUri.isNotBlank(),
                                isArabic = isAr,
                                onSelect = {
                                    if (voice == AdhanVoice.CUSTOM && settings.customSoundUri.isBlank()) {
                                        customAudioLauncher.launch(arrayOf("audio/*"))
                                    } else {
                                        updateSettings(settings.copy(adhanVoiceId = voice.id))
                                    }
                                },
                                onPreview = {
                                    togglePreview(previewKey, voice, settings.customSoundUri)
                                },
                                onPickFile = {
                                    customAudioLauncher.launch(arrayOf("audio/*"))
                                }
                            )
                        }
                    }
                }
            }

            // 4. Dedicated Independent Fajr Adhan Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.WbTwilight, null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    if (isAr) "صوت مستقل لأذان الفجر" else "Independent Fajr Adhan",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Switch(
                                checked = settings.useSeparateFajrSound,
                                onCheckedChange = { updateSettings(settings.copy(useSeparateFajrSound = it)) },
                                modifier = Modifier.testTag("adhan_separate_fajr_switch")
                            )
                        }
                        if (settings.useSeparateFajrSound) {
                            AdhanVoice.fajrVoices.forEach { voice ->
                                val selected = settings.fajrVoiceId == voice.id
                                val previewKey = "fajr_${voice.id}"
                                VoiceSelectionRow(
                                    label = if (isAr) voice.nameAr else voice.nameEn,
                                    selected = selected,
                                    isPlaying = playingPreviewKey == previewKey,
                                    isCustom = voice == AdhanVoice.CUSTOM,
                                    hasCustomFile = settings.customFajrSoundUri.isNotBlank(),
                                    isArabic = isAr,
                                    onSelect = {
                                        if (voice == AdhanVoice.CUSTOM && settings.customFajrSoundUri.isBlank()) {
                                            customFajrAudioLauncher.launch(arrayOf("audio/*"))
                                        } else {
                                            updateSettings(settings.copy(fajrVoiceId = voice.id))
                                        }
                                    },
                                    onPreview = {
                                        togglePreview(previewKey, voice, settings.customFajrSoundUri)
                                    },
                                    onPickFile = {
                                        customFajrAudioLauncher.launch(arrayOf("audio/*"))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 5. Pre-Prayer Reminder (Off / 5 / 10 / 15 min)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Alarm, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                if (isAr) "تنبيه قبل دخول وقت الصلاة" else "Pre-Prayer Reminder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0, 5, 10, 15).forEach { mins ->
                                FilterChip(
                                    selected = settings.preAlertMinutes == mins,
                                    onClick = { updateSettings(settings.copy(preAlertMinutes = mins)) },
                                    label = {
                                        Text(
                                            when {
                                                mins == 0 -> if (isAr) "إيقاف" else "Off"
                                                isAr -> "$mins د"
                                                else -> "$mins min"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("pre_alert_$mins")
                                )
                            }
                        }
                    }
                }
            }

            // 6. Per-Prayer Independent Toggles & Modes + Next Scheduled Time
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (isAr) "التحكم المستقل بكل صلاة والموعد المجدول" else "Per-Prayer Controls & Scheduled Times",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        PrayerAlarmScheduler.PRAYER_KEYS.forEachIndexed { idx, key ->
                            val enabled = settings.isPrayerEnabled(key)
                            val label = if (isAr) PrayerAlarmScheduler.PRAYER_NAMES_AR[key] ?: key
                            else PrayerAlarmScheduler.PRAYER_NAMES_EN[key] ?: key
                            val scheduled = schedulePlan.firstOrNull { it.prayerKey == key }
                            val overrideMode = settings.rawAlertModeFor(key)

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (enabled && scheduled != null) {
                                                val dayTxt = if (scheduled.isTomorrow) (if (isAr) "غداً" else "Tomorrow")
                                                else (if (isAr) "اليوم" else "Today")
                                                val tStr = com.example.data.TimeDateFormatter.formatTime24String(
                                                    scheduled.displayTime24,
                                                    com.example.data.LocalUse24Hour.current,
                                                    isAr
                                                )
                                                val exactTxt = if (scheduled.usesExactAlarm) (if (isAr) "دقيق" else "Exact")
                                                else (if (isAr) "تقريبي" else "Approx")
                                                "$dayTxt • $tStr • $exactTxt"
                                            } else if (!enabled) {
                                                if (isAr) "معطّل لهذه الصلاة فقط" else "Disabled for this prayer"
                                            } else "—",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { updateSettings(settings.withPrayerEnabled(key, it)) },
                                        modifier = Modifier.testTag("adhan_toggle_$key")
                                    )
                                }
                                if (enabled) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = overrideMode.isBlank(),
                                            onClick = { updateSettings(settings.withPrayerAlertMode(key, "")) },
                                            label = { Text(if (isAr) "افتراضي" else "Default", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        PrayerAlertMode.entries.forEach { mode ->
                                            FilterChip(
                                                selected = overrideMode == mode.id,
                                                onClick = { updateSettings(settings.withPrayerAlertMode(key, mode.id)) },
                                                label = { Text(if (isAr) mode.nameAr.substringBefore(" ") else mode.nameEn.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                            if (idx < PrayerAlarmScheduler.PRAYER_KEYS.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                    }
                }
            }

            // 7. Test Notification & Force Reschedule Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                PrayerAlarmScheduler.sendTestNotification(
                                    context = context,
                                    settings = settings,
                                    prayerKey = "dhuhr",
                                    cityName = if (isAr) activeCity.nameAr else activeCity.nameEn,
                                    isArabic = isAr
                                )
                                viewModel.showToast(if (isAr) "تم إرسال إشعار تجربة الأذان" else "Test Adhan notification sent")
                            },
                            modifier = Modifier.weight(1f).testTag("adhan_test_notification_btn")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "تجربة الأذان" else "Test Adhan")
                        }
                        OutlinedButton(
                            onClick = {
                                PrayerAlarmScheduler.sendTestNotification(
                                    context = context,
                                    settings = settings,
                                    prayerKey = "fajr",
                                    cityName = if (isAr) activeCity.nameAr else activeCity.nameEn,
                                    isArabic = isAr
                                )
                                viewModel.showToast(if (isAr) "تم إرسال إشعار تجربة أذان الفجر" else "Test Fajr notification sent")
                            },
                            modifier = Modifier.weight(1f).testTag("adhan_test_fajr_btn")
                        ) {
                            Icon(Icons.Filled.WbTwilight, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "تجربة الفجر" else "Test Fajr")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            PrayerAlarmScheduler.rebuildAllChannels(context)
                            viewModel.refreshLocalTimeAndPrayers(context = context, forceRecalc = true)
                            viewModel.showToast(
                                if (isAr) "تم تجديد قنوات صوت الأذان وإعادة ربط ملفات MP3"
                                else "Adhan sound channels rebuilt & rebound to MP3 assets"
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("adhan_rebuild_channels_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "تجديد قنوات إشعارات الصوت" else "Rebuild Sound Channels")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.refreshLocalTimeAndPrayers(context = context, forceRecalc = true)
                            viewModel.showToast(if (isAr) "تمت إعادة حساب وجدولة الصلوات الخمس محلياً" else "All 5 prayers recalculated & rescheduled locally")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("adhan_reschedule_now_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "إعادة جدولة التنبيهات الآن" else "Reschedule Alerts Now")
                    }
                    OutlinedButton(
                        onClick = onOpenDiagnostics,
                        modifier = Modifier.fillMaxWidth().testTag("adhan_open_diagnostics_btn")
                    ) {
                        Icon(Icons.Filled.AlarmOn, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "تشخيص نظام الوقت والأذان" else "Time & Adhan Diagnostics")
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    granted: Boolean,
    isArabic: Boolean,
    onAction: () -> Unit,
    buttonTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            if (granted) {
                Text(
                    if (isArabic) "مفعّل" else "Granted",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                TextButton(onClick = onAction, modifier = Modifier.testTag(buttonTag)) {
                    Text(if (isArabic) "تفعيل" else "Allow", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VoiceSelectionRow(
    label: String,
    selected: Boolean,
    isPlaying: Boolean,
    isCustom: Boolean,
    hasCustomFile: Boolean,
    isArabic: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
    onPickFile: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = when {
                        selected -> Icons.Filled.CheckCircle
                        isCustom -> Icons.Filled.AudioFile
                        else -> Icons.Filled.NotificationsOff
                    },
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    if (isCustom) {
                        Text(
                            if (hasCustomFile) (if (isArabic) "تم اختيار ملف محلي" else "Local file selected")
                            else (if (isArabic) "اضغط لاختيار ملف صوتي MP3/WAV" else "Tap to choose audio file"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCustom) {
                    TextButton(onClick = onPickFile) {
                        Text(if (isArabic) "اختيار" else "Pick", style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(
                    onClick = onPreview,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (isArabic) "معاينة الصوت" else "Preview sound",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
