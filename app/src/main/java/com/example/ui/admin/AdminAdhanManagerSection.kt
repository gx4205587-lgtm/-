package com.example.ui.admin

import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerAlarmScheduler
import com.example.model.AdhanManagerValidator
import com.example.model.AdhanVoice
import com.example.model.AdhanVoiceDoc
import com.example.model.PrayerAlertMode
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.appStrings

@Composable
fun AdminAdhanManagerSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current

    val configUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val config = (configUi as? UiState.Success)?.data
    val voicesUi by viewModel.adhanVoicesState.collectAsStateWithLifecycle()
    val voices = (voicesUi as? UiState.Success)?.data.orEmpty()
    val errorLogsUi by viewModel.adhanErrorLogsState.collectAsStateWithLifecycle()
    val errorLogs = (errorLogsUi as? UiState.Success)?.data.orEmpty()

    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val userSettings by viewModel.activeCitySettings.collectAsStateWithLifecycle()
    val prayerUi by viewModel.prayerTimesState.collectAsStateWithLifecycle()
    val hijriDayOffset by viewModel.hijriDayOffset.collectAsStateWithLifecycle()

    // Preview player lifecycle (supports local raw assets, picked local URIs, and HTTPS URLs)
    var previewKey by remember { mutableStateOf<String?>(null) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var pendingDeleteVoice by remember { mutableStateOf<com.example.model.AdhanVoiceDoc?>(null) }
    var pendingDeleteErrorId by remember { mutableStateOf<String?>(null) }

    fun stopAudio() {
        runCatching {
            activePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        activePlayer = null
        previewKey = null
    }

    fun playPreview(key: String, localAssetKey: String, urlOrUri: String) {
        if (previewKey == key) {
            stopAudio()
            return
        }
        stopAudio()
        val uri: Uri? = when {
            urlOrUri.isNotBlank() -> Uri.parse(urlOrUri)
            localAssetKey.isNotBlank() -> Uri.parse("android.resource://${context.packageName}/raw/$localAssetKey")
            else -> null
        }
        if (uri == null) return
        previewKey = key
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener { stopAudio() }
                setOnErrorListener { _, _, _ -> stopAudio(); true }
                if (urlOrUri.startsWith("https://", ignoreCase = true)) {
                    setOnPreparedListener { start() }
                    prepareAsync()
                } else {
                    prepare()
                    start()
                }
            }
            activePlayer = mp
        }.onFailure {
            stopAudio()
            viewModel.showToast(if (isAr) "تعذّر تشغيل معاينة الصوت" else "Could not preview audio")
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAudio() }
    }

    // Defaults form state (never overwrites users without their consent!)
    var defModeId by remember(config) { mutableStateOf(config?.adhanDefaultModeId?.ifBlank { "adhan" } ?: "adhan") }
    var defVoiceId by remember(config) { mutableStateOf(config?.adhanDefaultVoiceId?.ifBlank { "makkah" } ?: "makkah") }
    var defFajrVoiceId by remember(config) { mutableStateOf(config?.adhanDefaultFajrVoiceId?.ifBlank { "fajr_special" } ?: "fajr_special") }
    var defShortId by remember(config) { mutableStateOf(config?.adhanDefaultShortToneId?.ifBlank { "short_tone" } ?: "short_tone") }
    var defPreAlert by remember(config) { mutableIntStateOf((config?.adhanDefaultPreAlertMin ?: 10L).toInt().let { if (it in setOf(0, 5, 10, 15)) it else 10 }) }
    var defPrayers by remember(config) {
        mutableStateOf(
            config?.adhanDefaultEnabledPrayers?.ifEmpty { listOf("fajr", "dhuhr", "asr", "maghrib", "isha") }?.toSet()
                ?: setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        )
    }

    // Voice editor dialog state
    var editingVoice by remember { mutableStateOf<AdhanVoiceDoc?>(null) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    val hasNotifPerm = remember(activeCity) { PrayerAlarmScheduler.hasNotificationPermission(context) }
    val canExact = remember(activeCity) { PrayerAlarmScheduler.canScheduleExactAlarms(context) }
    val todayTimes = (prayerUi as? UiState.Success)?.data
    val schedulePlan = remember(activeCity, todayTimes, userSettings, hijriDayOffset, canExact) {
        if (todayTimes != null) {
            PrayerAlarmScheduler.buildSchedulePlan(activeCity, todayTimes, userSettings, System.currentTimeMillis(), hijriDayOffset, canExact)
        } else emptyList()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Privacy / Local-Choice Protection Banner
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Shield, null, tint = MaterialTheme.colorScheme.primary)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (isAr) "إدارة الأذان وتنبيهات الصلاة (حماية اختيارات المستخدم)" else "Adhan Manager (User Choice Protected)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "تُحفظ إعدادات المستخدم محلياً؛ نشر افتراضيات جديدة هنا لا يُلغي اختيارات المستخدم دون موافقته الصريحة."
                            else "User preferences stay local; publishing new defaults here never overrides them without explicit consent.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Global Default Prayer Alert Policy
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (isAr) "التنبيهات الافتراضية للمستخدمين (إصدار v${config?.adhanAudioCatalogVersion ?: 1L})"
                        else "Default User Alerts (v${config?.adhanAudioCatalogVersion ?: 1L})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Text(if (isAr) "النمط الافتراضي:" else "Default mode:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrayerAlertMode.entries.forEach { mode ->
                            FilterChip(
                                selected = defModeId == mode.id,
                                onClick = { defModeId = mode.id },
                                label = { Text(if (isAr) mode.nameAr else mode.nameEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(if (isAr) "تفعيل التنبيه الافتراضي للصلوات:" else "Default enabled prayers:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrayerAlarmScheduler.PRAYER_KEYS.forEach { key ->
                            val lbl = if (isAr) PrayerAlarmScheduler.PRAYER_NAMES_AR[key] ?: key else PrayerAlarmScheduler.PRAYER_NAMES_EN[key] ?: key
                            FilterChip(
                                selected = key in defPrayers,
                                onClick = {
                                    defPrayers = if (key in defPrayers) defPrayers - key else defPrayers + key
                                },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(if (isAr) "التنبيه قبل الصلاة:" else "Pre-prayer alert:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 5, 10, 15).forEach { mins ->
                            FilterChip(
                                selected = defPreAlert == mins,
                                onClick = { defPreAlert = mins },
                                label = {
                                    Text(if (mins == 0) (if (isAr) "إيقاف" else "Off") else (if (isAr) "$mins د" else "${mins}m"), style = MaterialTheme.typography.labelSmall)
                                }
                            )
                        }
                    }

                    Text(if (isAr) "الصوت الافتراضي (الصلوات الأربع):" else "Default standard voice:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(AdhanVoice.MAKKAH, AdhanVoice.MADINAH, AdhanVoice.ALAFASY).forEach { v ->
                            FilterChip(
                                selected = defVoiceId == v.id,
                                onClick = { defVoiceId = v.id },
                                label = { Text(if (isAr) v.nameAr else v.nameEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(if (isAr) "صوت أذان الفجر المستقل:" else "Independent Fajr voice:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(AdhanVoice.FAJR_SPECIAL, AdhanVoice.MAKKAH, AdhanVoice.MADINAH, AdhanVoice.ALAFASY).forEach { v ->
                            FilterChip(
                                selected = defFajrVoiceId == v.id,
                                onClick = { defFajrVoiceId = v.id },
                                label = { Text(if (isAr) v.nameAr else v.nameEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.saveAdhanDefaultsAdmin(
                                defaultModeId = defModeId,
                                defaultVoiceId = defVoiceId,
                                defaultFajrVoiceId = defFajrVoiceId,
                                defaultShortToneId = defShortId,
                                defaultPreAlertMin = defPreAlert,
                                enabledPrayers = defPrayers.toList()
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_adhan_defaults_btn")
                    ) {
                        Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "حفظ ونشر الافتراضيات (مع موافقة المستخدم)" else "Publish Defaults (Opt-In)")
                    }
                }
            }
        }

        // 3. Audio Catalog & Versions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isAr) "مكتبة أصوات الأذان والإصدارات (${voices.size})" else "Adhan Audio & Versions (${voices.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (voices.isEmpty()) {
                        OutlinedButton(onClick = { viewModel.seedBuiltInAdhanVoicesAdmin() }) {
                            Text(if (isAr) "تحميل المدمج" else "Seed", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Button(
                        onClick = {
                            editingVoice = AdhanVoiceDoc(version = 1L, active = true, category = "standard")
                            showVoiceDialog = true
                        },
                        modifier = Modifier.testTag("admin_add_adhan_voice_btn")
                    ) {
                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "إضافة صوت" else "Add Voice", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Voice catalog entries
        items(voices, key = { it.id }) { voice ->
            val catLabel = when (voice.category) {
                "fajr" -> if (isAr) "فجر مستقل" else "Fajr"
                "short" -> if (isAr) "تنبيه قصير" else "Short Tone"
                else -> if (isAr) "أذان عام" else "Standard"
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${if (isAr) voice.nameAr else voice.nameEn} • v${voice.version}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                listOfNotNull(
                                    catLabel,
                                    (if (isAr) voice.muezzinAr else voice.muezzinEn).takeIf { it.isNotBlank() },
                                    if (voice.durationSec > 0) "${voice.durationSec}s" else null,
                                    if (voice.fileSizeKb > 0) "${voice.fileSizeKb} KB" else null
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            val isPlaying = previewKey == voice.id
                            IconButton(
                                onClick = { playPreview(voice.id, voice.localAssetKey, voice.audioUrl) }
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (isAr) "معاينة" else "Preview",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { editingVoice = voice; showVoiceDialog = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = if (isAr) "تعديل" else "Edit")
                            }
                            IconButton(
                                onClick = { pendingDeleteVoice = voice },
                                modifier = Modifier.testTag("admin_delete_voice_${voice.id}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (voice.active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = if (voice.active) (if (isAr) "مفعّل" else "Active") else (if (isAr) "معطّل" else "Disabled"),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (voice.isDefaultFajr) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.WbTwilight, null, modifier = Modifier.size(12.dp))
                                    Text(if (isAr) "افتراضي الفجر" else "Fajr Default", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (voice.isDefaultStandard) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                Text(if (isAr) "افتراضي عام" else "Standard Default", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }

        // 4. Scheduling Status Review
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.AlarmOn, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isAr) "مراجعة حالة جدولة الإشعارات (هذا الجهاز)" else "Scheduling Status Review (This Device)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip(
                            label = if (isAr) "الإشعارات" else "Notifications",
                            ok = hasNotifPerm,
                            modifier = Modifier.weight(1f)
                        )
                        StatusChip(
                            label = if (isAr) "المنبه الدقيق" else "Exact Alarm",
                            ok = canExact,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        "${if (isAr) activeCity.nameAr else activeCity.nameEn} • ${activeCity.timeZoneId} • ${schedulePlan.size}/5 ${if (isAr) "صلوات مجدولة" else "scheduled"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    schedulePlan.forEach { entry ->
                        val pLbl = if (isAr) PrayerAlarmScheduler.PRAYER_NAMES_AR[entry.prayerKey] ?: entry.prayerKey
                        else PrayerAlarmScheduler.PRAYER_NAMES_EN[entry.prayerKey] ?: entry.prayerKey
                        val tStr = com.example.data.TimeDateFormatter.formatTime24String(
                            entry.displayTime24,
                            com.example.data.LocalUse24Hour.current,
                            isAr
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$pLbl (${if (entry.isTomorrow) (if (isAr) "غداً" else "Tmrw") else (if (isAr) "اليوم" else "Today")})", style = MaterialTheme.typography.labelSmall)
                            Text("$tStr • ${entry.mode.id} • ${entry.voice.id}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 5. Alert Error Reports
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.BugReport, null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                if (isAr) "تقارير أخطاء التنبيهات (${errorLogs.size})" else "Alert Error Reports (${errorLogs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = {
                            viewModel.submitAdhanDiagnosticReport(
                                context = context,
                                prayerKey = "system",
                                errorCode = if (hasNotifPerm && canExact) "diagnostic_ok" else "permission_missing",
                                errorMessage = "API=${android.os.Build.VERSION.SDK_INT}, notif=$hasNotifPerm, exact=$canExact, scheduled=${schedulePlan.size}"
                            )
                        }) {
                            Text(if (isAr) "فحص وتسجيل" else "Log Check", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (errorLogs.isEmpty()) {
                        Text(
                            if (isAr) "لا توجد تقارير أخطاء حالياً." else "No error reports logged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        errorLogs.forEach { log ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${log.errorCode} • API ${log.androidApi}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(log.errorMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "exact=${log.canExactAlarm} • notif=${log.hasNotifPermission} • city=${log.cityId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteErrorId = log.id },
                                        modifier = Modifier.testTag("admin_delete_adhan_err_${log.id}")
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف التقرير" else "Delete report", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVoiceDialog && editingVoice != null) {
        AdhanVoiceEditorDialog(
            initial = editingVoice!!,
            isArabic = isAr,
            onDismiss = { stopAudio(); showVoiceDialog = false; editingVoice = null },
            onSave = { doc ->
                stopAudio()
                viewModel.saveAdhanVoiceAdmin(doc)
                showVoiceDialog = false
                editingVoice = null
            }
        )
    }

    pendingDeleteVoice?.let { voice ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) voice.nameAr else voice.nameEn.ifBlank { voice.nameAr },
            onConfirm = {
                viewModel.deleteAdhanVoiceAdmin(voice.id, voice.nameAr)
                pendingDeleteVoice = null
            },
            onDismiss = { pendingDeleteVoice = null }
        )
    }

    pendingDeleteErrorId?.let { errId ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) "تقرير خطأ التنبيه" else "Adhan Error Report",
            onConfirm = {
                viewModel.deleteAdhanErrorLogAdmin(errId)
                pendingDeleteErrorId = null
            },
            onDismiss = { pendingDeleteErrorId = null }
        )
    }
}

@Composable
private fun StatusChip(label: String, ok: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (ok) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                if (ok) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Text(
                "$label: ${if (ok) "OK" else "Missing"}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AdhanVoiceEditorDialog(
    initial: AdhanVoiceDoc,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (AdhanVoiceDoc) -> Unit
) {
    val context = LocalContext.current
    var nameAr by remember(initial) { mutableStateOf(initial.nameAr) }
    var nameEn by remember(initial) { mutableStateOf(initial.nameEn) }
    var muezzinAr by remember(initial) { mutableStateOf(initial.muezzinAr) }
    var muezzinEn by remember(initial) { mutableStateOf(initial.muezzinEn) }
    var category by remember(initial) { mutableStateOf(initial.category) }
    var audioUrl by remember(initial) { mutableStateOf(initial.audioUrl) }
    var localAssetKey by remember(initial) { mutableStateOf(initial.localAssetKey) }
    var version by remember(initial) { mutableLongStateOf(initial.version.coerceAtLeast(1L)) }
    var durationSec by remember(initial) { mutableLongStateOf(initial.durationSec) }
    var fileSizeKb by remember(initial) { mutableLongStateOf(initial.fileSizeKb) }
    var active by remember(initial) { mutableStateOf(initial.active) }
    var isDefStd by remember(initial) { mutableStateOf(initial.isDefaultStandard) }
    var isDefFajr by remember(initial) { mutableStateOf(initial.isDefaultFajr) }
    var isDefShort by remember(initial) { mutableStateOf(initial.isDefaultShort) }
    var pickedFileName by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) pickedFileName = c.getString(nameIdx).orEmpty()
                        if (sizeIdx >= 0) fileSizeKb = (c.getLong(sizeIdx) / 1024L).coerceIn(0L, 50000L)
                    }
                }
                val mmr = MediaMetadataRetriever()
                mmr.setDataSource(context, uri)
                val durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                durationSec = (durMs / 1000L).coerceIn(0L, 600L)
                mmr.release()
                if (nameAr.isBlank() && pickedFileName.isNotBlank()) {
                    nameAr = pickedFileName.substringBeforeLast(".")
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) (if (isArabic) "إضافة صوت أذان" else "Add Adhan Voice") else (if (isArabic) "تعديل صوت الأذان" else "Edit Adhan Voice")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text(if (isArabic) "الاسم بالعربية *" else "Name (AR) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(if (isArabic) "الاسم بالإنجليزية" else "Name (EN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = muezzinAr, onValueChange = { muezzinAr = it }, label = { Text(if (isArabic) "اسم المؤذن / المصدر" else "Muezzin / Source") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("standard" to (if (isArabic) "عام" else "Standard"), "fajr" to (if (isArabic) "فجر مستقل" else "Fajr"), "short" to (if (isArabic) "قصير" else "Short")).forEach { (k, lbl) ->
                        FilterChip(selected = category == k, onClick = { category = k }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                    }
                }

                OutlinedButton(onClick = { filePicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.AudioFile, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        pickedFileName.ifBlank { if (isArabic) "قراءة بيانات ملف صوتي محلي (مدة/حجم)" else "Inspect Local Audio File" },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedTextField(
                    value = audioUrl,
                    onValueChange = { audioUrl = it },
                    label = { Text(if (isArabic) "رابط ملف الصوت HTTPS (اختياري مع ملف مدمج)" else "HTTPS Audio URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(if (isArabic) "أو اختر ملفاً مدمجاً محلياً:" else "Or select built-in local asset:", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AdhanManagerValidator.BUILT_IN_ASSET_KEYS.forEach { asset ->
                        FilterChip(selected = localAssetKey == asset, onClick = { localAssetKey = if (localAssetKey == asset) "" else asset }, label = { Text(asset.removePrefix("adhan_"), style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isArabic) "رقم الإصدار" else "Version", style = MaterialTheme.typography.labelMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { version = (version - 1L).coerceAtLeast(1L) }) { Icon(Icons.Filled.Remove, null) }
                        Text("v$version", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { version = (version + 1L).coerceAtMost(1000L) }) { Icon(Icons.Filled.Add, null) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isArabic) "مفعّل في الكتالوج" else "Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = isDefStd, onClick = { isDefStd = !isDefStd }, label = { Text(if (isArabic) "افتراضي عام" else "Default Std", style = MaterialTheme.typography.labelSmall) })
                    FilterChip(selected = isDefFajr, onClick = { isDefFajr = !isDefFajr }, label = { Text(if (isArabic) "افتراضي الفجر" else "Default Fajr", style = MaterialTheme.typography.labelSmall) })
                    FilterChip(selected = isDefShort, onClick = { isDefShort = !isDefShort }, label = { Text(if (isArabic) "افتراضي قصير" else "Default Short", style = MaterialTheme.typography.labelSmall) })
                }
                validationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val doc = initial.copy(
                    nameAr = nameAr.trim(),
                    nameEn = nameEn.ifBlank { nameAr }.trim(),
                    muezzinAr = muezzinAr.trim(),
                    muezzinEn = muezzinEn.trim(),
                    category = category,
                    audioUrl = audioUrl.trim(),
                    localAssetKey = localAssetKey.trim(),
                    version = version,
                    durationSec = durationSec,
                    fileSizeKb = fileSizeKb,
                    active = active,
                    isDefaultStandard = isDefStd,
                    isDefaultFajr = isDefFajr,
                    isDefaultShort = isDefShort
                )
                val err = AdhanManagerValidator.validateVoice(doc)
                if (err != null) validationError = err else onSave(doc)
            }) { Text(if (isArabic) "حفظ" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isArabic) "إلغاء" else "Cancel") }
        }
    )
}
