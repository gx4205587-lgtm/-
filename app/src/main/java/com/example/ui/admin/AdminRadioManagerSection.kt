package com.example.ui.admin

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Mp3QuranRadioApi
import com.example.model.AudioFormat
import com.example.model.AudioUrlResolver
import com.example.model.DownloadStatsStore
import com.example.model.RadioCategory
import com.example.model.RadioCountry
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioHealthStatus
import com.example.model.RadioStationDoc
import com.example.data.TimeDateFormatter
import com.example.model.RadioStreamFormat
import com.example.ui.OfflineRadioController
import com.example.ui.appStrings
import kotlinx.coroutines.launch

@Composable
fun AdminRadioManagerSection(
    radioController: OfflineRadioController,
    use24Hour: Boolean = true
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val scope = rememberCoroutineScope()
    val stations by radioController.stations.collectAsStateWithLifecycle()
    val episodes by radioController.episodes.collectAsStateWithLifecycle()
    val isCheckingHealth by radioController.isCheckingHealth.collectAsStateWithLifecycle()

    var subTab by remember { mutableIntStateOf(0) } // 0 = stations, 1 = episodes & playlist order

    // Station form state
    var stId by remember { mutableStateOf("") }
    var stNameAr by remember { mutableStateOf("") }
    var stNameEn by remember { mutableStateOf("") }
    var stDescAr by remember { mutableStateOf("") }
    var stDescEn by remember { mutableStateOf("") }
    var stCategory by remember { mutableStateOf(RadioCategory.QURAN.key) }
    var stCountryCode by remember { mutableStateOf(RadioCountry.SA.code) }
    var stFormat by remember { mutableStateOf(RadioStreamFormat.MP3.key) }
    var stHealth by remember { mutableStateOf(RadioHealthStatus.WORKING.key) }
    var stFeatured by remember { mutableStateOf(false) }
    var stLiveUrl by remember { mutableStateOf("") }
    var stImageUrl by remember { mutableStateOf("") }
    var stLogoUrl by remember { mutableStateOf("") }
    var stSortOrder by remember { mutableStateOf("1") }
    var stLicense by remember { mutableStateOf("QuranicAudio / Licensed Source") }
    var stLicenseVerified by remember { mutableStateOf(true) }
    var stEnabled by remember { mutableStateOf(true) }
    var stAllowOffline by remember { mutableStateOf(true) }
    var stReciterHintAr by remember { mutableStateOf("") }
    var stReciterHintEn by remember { mutableStateOf("") }
    var stHealthResult by remember { mutableStateOf<String?>(null) }

    // Episode form state
    var selectedStationId by remember { mutableStateOf(stations.firstOrNull()?.id ?: "quran_kareem") }
    var epId by remember { mutableStateOf("") }
    var epTitleAr by remember { mutableStateOf("") }
    var epTitleEn by remember { mutableStateOf("") }
    var epReciterAr by remember { mutableStateOf("") }
    var epReciterEn by remember { mutableStateOf("") }
    var epSurahNum by remember { mutableStateOf("0") }
    var epAyahInfo by remember { mutableStateOf("") }
    var epAudioUrl by remember { mutableStateOf("") }
    var epEstMb by remember { mutableStateOf("5") }
    var epAudioFormat by remember { mutableStateOf("mp3") }
    var epLowUrl by remember { mutableStateOf("") }
    var epLowBitrate by remember { mutableStateOf("40") }
    var epLowMb by remember { mutableStateOf("") }
    var epMedUrl by remember { mutableStateOf("") }
    var epMedBitrate by remember { mutableStateOf("64") }
    var epMedMb by remember { mutableStateOf("") }
    var epHighUrl by remember { mutableStateOf("") }
    var epHighBitrate by remember { mutableStateOf("128") }
    var epHighMb by remember { mutableStateOf("") }
    var epDownloadAllowed by remember { mutableStateOf(true) }
    var epLicense by remember { mutableStateOf("Licensed Public Islamic Audio") }
    var epLicenseVerified by remember { mutableStateOf(true) }
    var verifyStatus by remember { mutableStateOf<String?>(null) }
    val downloadStats by DownloadStatsStore.stats.collectAsStateWithLifecycle()
    var isSavingStation by remember { mutableStateOf(false) }
    var isSavingEpisode by remember { mutableStateOf(false) }
    var pendingDeleteStation by remember { mutableStateOf<RadioStationDoc?>(null) }
    var pendingDeleteEpisode by remember { mutableStateOf<RadioEpisodeDoc?>(null) }

    val stationEpisodes = remember(episodes, selectedStationId) {
        episodes.filter { it.stationId == selectedStationId }
            .sortedWith(compareBy<RadioEpisodeDoc> { it.sortOrder }.thenBy { it.titleAr })
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    label = { Text(if (isAr) "المحطات (${stations.size})" else "Stations (${stations.size})") },
                    modifier = Modifier.testTag("admin_radio_tab_stations")
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    label = { Text(if (isAr) "الحلقات والترتيب" else "Episodes & Order") },
                    modifier = Modifier.testTag("admin_radio_tab_episodes")
                )
                OutlinedButton(
                    onClick = { radioController.verifyAllLiveStreams(isAr) },
                    enabled = !isCheckingHealth,
                    modifier = Modifier.testTag("admin_radio_check_all_health_btn")
                ) {
                    Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "فحص جميع الروابط" else "Check All")
                }
                OutlinedButton(onClick = { radioController.seedBuiltInStationsAdmin(isAr) }) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "مزامنة الافتراضيات" else "Seed Defaults")
                }
                val unavailableEnabledCount = stations.count {
                    it.enabled && it.effectiveHealthStatus == RadioHealthStatus.UNAVAILABLE && !it.allowOfflinePlaylist
                }
                if (unavailableEnabledCount > 0) {
                    OutlinedButton(
                        onClick = {
                            stations.filter {
                                it.enabled && it.effectiveHealthStatus == RadioHealthStatus.UNAVAILABLE && !it.allowOfflinePlaylist
                            }.forEach { st ->
                                radioController.saveStationAdmin(st.copy(enabled = false), isAr)
                            }
                        },
                        modifier = Modifier.testTag("admin_radio_hide_unavailable_btn")
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "إخفاء المتوقفة ($unavailableEnabledCount)" else "Hide Unavailable ($unavailableEnabledCount)")
                    }
                }
            }
        }

        if (subTab == 0) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (stId.isNotBlank()) (if (isAr) "تعديل محطة: $stId" else "Edit Station: $stId") else (if (isAr) "إضافة محطة إذاعية جديدة" else "Add New Radio Station"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(value = stNameAr, onValueChange = { stNameAr = it }, label = { Text(if (isAr) "اسم الإذاعة بالعربية" else "Arabic Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = stNameEn, onValueChange = { stNameEn = it }, label = { Text("English Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = stDescAr, onValueChange = { stDescAr = it }, label = { Text(if (isAr) "وصف عربي" else "Arabic Description") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = stDescEn, onValueChange = { stDescEn = it }, label = { Text("English Description") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = stReciterHintAr, onValueChange = { stReciterHintAr = it }, label = { Text(if (isAr) "القارئ/الوصف المختصر" else "Reciter Hint (AR)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = stReciterHintEn, onValueChange = { stReciterHintEn = it }, label = { Text("Reciter Hint (EN)") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = stLiveUrl, onValueChange = { stLiveUrl = it }, label = { Text(if (isAr) "رابط البث المباشر HTTPS" else "Live Stream URL HTTPS") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = stLogoUrl, onValueChange = { stLogoUrl = it }, label = { Text(if (isAr) "رابط الشعار HTTPS" else "Logo URL HTTPS") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = stImageUrl, onValueChange = { stImageUrl = it }, label = { Text(if (isAr) "صورة الغلاف HTTPS" else "Cover URL HTTPS") }, modifier = Modifier.weight(1f))
                        }

                        Text(if (isAr) "الدولة:" else "Country:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RadioCountry.entries.filter { it != RadioCountry.ALL }.forEach { c ->
                                FilterChip(
                                    selected = stCountryCode == c.code,
                                    onClick = { stCountryCode = c.code },
                                    label = { Text(if (isAr) c.nameAr else c.nameEn, maxLines = 1) }
                                )
                            }
                        }

                        Text(if (isAr) "التصنيف:" else "Category:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RadioCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = stCategory == cat.key,
                                    onClick = { stCategory = cat.key },
                                    label = { Text(if (isAr) cat.labelAr else cat.labelEn, maxLines = 1) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            RadioStreamFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = stFormat == fmt.key,
                                    onClick = { stFormat = fmt.key },
                                    label = { Text(fmt.label, maxLines = 1) }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            OutlinedTextField(value = stSortOrder, onValueChange = { stSortOrder = it.filter(Char::isDigit).take(4) }, label = { Text(if (isAr) "ترتيب" else "Order") }, modifier = Modifier.width(86.dp))
                        }

                        Text(if (isAr) "حالة عمل البث:" else "Stream Health:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RadioHealthStatus.entries.forEach { hs ->
                                FilterChip(
                                    selected = stHealth == hs.key,
                                    onClick = { stHealth = hs.key },
                                    label = { Text(if (isAr) hs.labelAr else hs.labelEn, maxLines = 1) }
                                )
                            }
                        }

                        stHealthResult?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }

                        OutlinedTextField(value = stLicense, onValueChange = { stLicense = it }, label = { Text(if (isAr) "المصدر وحقوق إعادة البث" else "Source & Rebroadcast Rights") }, modifier = Modifier.fillMaxWidth())

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isAr) "محطة مميزة (Featured)" else "Featured Station")
                            Switch(checked = stFeatured, onCheckedChange = { stFeatured = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isAr) "تم التحقق من حقوق البث" else "Rights / License Verified")
                            Switch(checked = stLicenseVerified, onCheckedChange = { stLicenseVerified = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isAr) "ظاهرة ومفعّلة للمستخدمين" else "Visible / Enabled")
                            Switch(checked = stEnabled, onCheckedChange = { stEnabled = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isAr) "السماح بقائمة محلية دون إنترنت" else "Allow Offline Playlist")
                            Switch(checked = stAllowOffline, onCheckedChange = { stAllowOffline = it })
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    stHealthResult = if (isAr) "جاري فحص رابط البث..." else "Checking stream..."
                                    scope.launch {
                                        val report = Mp3QuranRadioApi.checkStreamHealthDetailed(stLiveUrl)
                                        stHealth = report.status.key
                                        stFormat = report.format.key
                                        stHealthResult = (if (isAr) "النتيجة: ${report.status.labelAr}" else "Result: ${report.status.labelEn}") +
                                            " • ${report.message}"
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.HealthAndSafety, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "فحص البث" else "Test URL")
                            }
                            Button(
                                onClick = {
                                    if (isSavingStation) return@Button
                                    if (stNameAr.isBlank() && stNameEn.isBlank()) {
                                        stHealthResult = if (isAr) "أدخل اسم المحطة أولاً" else "Enter station name first"
                                        return@Button
                                    }
                                    val cObj = RadioCountry.fromCode(stCountryCode)
                                    // Publish gate: prevent enabling a live-only station whose link failed health check
                                    val safeEnabled = if (stLiveUrl.isNotBlank() && stHealth == RadioHealthStatus.UNAVAILABLE.key && !stAllowOffline) {
                                        stHealthResult = if (isAr) "⚠ تم الحفظ مخفياً لأن رابط البث غير متاح حالياً" else "⚠ Saved hidden because stream URL is unavailable"
                                        false
                                    } else stEnabled
                                    isSavingStation = true
                                    radioController.saveStationAdmin(
                                        RadioStationDoc(
                                            id = stId,
                                            nameAr = stNameAr,
                                            nameEn = stNameEn,
                                            descriptionAr = stDescAr,
                                            descriptionEn = stDescEn,
                                            category = stCategory,
                                            liveStreamUrl = stLiveUrl,
                                            imageUrl = stImageUrl,
                                            logoUrl = stLogoUrl,
                                            countryCode = cObj.code,
                                            countryAr = cObj.nameAr,
                                            countryEn = cObj.nameEn,
                                            streamFormat = stFormat,
                                            featured = stFeatured,
                                            healthStatus = stHealth,
                                            lastCheckedAtMs = System.currentTimeMillis(),
                                            reciterHintAr = stReciterHintAr,
                                            reciterHintEn = stReciterHintEn,
                                            sortOrder = stSortOrder.toLongOrNull() ?: 1L,
                                            enabled = safeEnabled,
                                            allowOfflinePlaylist = stAllowOffline,
                                            licenseInfo = stLicense,
                                            licenseVerified = stLicenseVerified
                                        ),
                                        isAr
                                    ) { ok ->
                                        isSavingStation = false
                                        if (ok) {
                                            stId = ""; stNameAr = ""; stNameEn = ""; stDescAr = ""; stDescEn = ""
                                            stLiveUrl = ""; stImageUrl = ""; stLogoUrl = ""; stReciterHintAr = ""; stReciterHintEn = ""
                                            if (safeEnabled == stEnabled) stHealthResult = null
                                        }
                                    }
                                },
                                enabled = !isSavingStation,
                                modifier = Modifier.weight(1f).testTag("admin_radio_save_station_btn")
                            ) {
                                if (isSavingStation) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(if (isAr) "حفظ ونشر" else "Save")
                            }
                        }
                    }
                }
            }

            itemsIndexed(stations, key = { _, s -> s.id }) { _, st ->
                val hs = st.effectiveHealthStatus
                val hsColor = when (hs) {
                    RadioHealthStatus.WORKING -> Color(0xFF15803D)
                    RadioHealthStatus.PAUSED -> Color(0xFFD97706)
                    RadioHealthStatus.UNAVAILABLE -> Color(0xFFB91C1C)
                }
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (st.featured) Icon(Icons.Filled.Star, null, tint = Color(0xFFD4AF37), modifier = Modifier.size(15.dp))
                                Text("${st.sortOrder}. ${if (isAr) st.nameAr else st.nameEn}", fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "${st.countryCode} • ${st.category} • ${st.effectiveFormat.label} • ${if (isAr) hs.labelAr else hs.labelEn}" +
                                    if (!st.enabled) (if (isAr) " • مخفية" else " • Hidden") else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (st.hasLiveStream) hsColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (st.lastCheckedAtMs > 0L) {
                                Text(
                                    text = (if (isAr) "آخر فحص: " else "Checked: ") +
                                        TimeDateFormatter.formatEpochDateTime(
                                            epochMs = st.lastCheckedAtMs,
                                            use24Hour = use24Hour,
                                            isArabic = isAr,
                                            includeSeconds = false
                                        ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (st.hasLiveStream) {
                            IconButton(onClick = { radioController.playStationLiveOrFallback(st, isAr) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Test Play", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(onClick = { radioController.verifyStationStreamHealth(st, isAr) }) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = "Check")
                        }
                        IconButton(onClick = {
                            stId = st.id; stNameAr = st.nameAr; stNameEn = st.nameEn
                            stDescAr = st.descriptionAr; stDescEn = st.descriptionEn
                            stCategory = st.category; stCountryCode = st.countryCode
                            stFormat = st.streamFormat; stHealth = st.healthStatus
                            stFeatured = st.featured; stLiveUrl = st.liveStreamUrl
                            stImageUrl = st.imageUrl; stLogoUrl = st.logoUrl
                            stReciterHintAr = st.reciterHintAr; stReciterHintEn = st.reciterHintEn
                            stSortOrder = st.sortOrder.toString(); stLicense = st.licenseInfo
                            stLicenseVerified = st.licenseVerified; stEnabled = st.enabled; stAllowOffline = st.allowOfflinePlaylist
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = null)
                        }
                        IconButton(
                            onClick = { pendingDeleteStation = st },
                            modifier = Modifier.testTag("admin_delete_station_${st.id}")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف المحطة" else "Delete station", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isAr) "إحصائيات التنزيل الكلية (تلاوات وإذاعة)" else "Download Stats Summary",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr) {
                                "${downloadStats.totalDownloads} تنزيل • ضعيفة ${downloadStats.lowCount} • متوسطة ${downloadStats.mediumCount} • عالية ${downloadStats.highCount} • ${AudioUrlResolver.formatBytes(downloadStats.totalBytes)}"
                            } else {
                                "${downloadStats.totalDownloads} total • Low ${downloadStats.lowCount} • Med ${downloadStats.mediumCount} • High ${downloadStats.highCount} • ${AudioUrlResolver.formatBytes(downloadStats.totalBytes)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isAr) "إضافة أو تعديل حلقة صوتية مسجلة" else "Add / Edit Recorded Radio Episode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = selectedStationId, onValueChange = { selectedStationId = it }, label = { Text(if (isAr) "معرف المحطة (stationId)" else "Station ID") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = epTitleAr, onValueChange = { epTitleAr = it }, label = { Text(if (isAr) "عنوان الحلقة بالعربية" else "Title (AR)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = epTitleEn, onValueChange = { epTitleEn = it }, label = { Text("Title (EN)") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = epReciterAr, onValueChange = { epReciterAr = it }, label = { Text(if (isAr) "القارئ / المتحدث" else "Reciter (AR)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = epReciterEn, onValueChange = { epReciterEn = it }, label = { Text("Reciter (EN)") }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = epSurahNum, onValueChange = { epSurahNum = it.filter(Char::isDigit).take(3) }, label = { Text(if (isAr) "رقم السورة" else "Surah #") }, modifier = Modifier.weight(0.7f))
                            OutlinedTextField(value = epAyahInfo, onValueChange = { epAyahInfo = it }, label = { Text(if (isAr) "الآيات" else "Ayahs") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = epEstMb, onValueChange = { epEstMb = it.filter { c -> c.isDigit() || c == '.' }.take(5) }, label = { Text("MB") }, modifier = Modifier.weight(0.6f))
                        }
                        OutlinedTextField(value = epAudioUrl, onValueChange = { epAudioUrl = it }, label = { Text(if (isAr) "رابط الصوت الرئيسي HTTPS" else "Primary Audio URL HTTPS") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            AudioFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = epAudioFormat.equals(fmt.ext, ignoreCase = true),
                                    onClick = { epAudioFormat = fmt.ext },
                                    label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text(
                            text = if (isAr) "جودات التنزيل المتاحة فعلياً (اختياري)" else "Optional Multi-Quality URLs",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(value = epLowUrl, onValueChange = { epLowUrl = it }, label = { Text(if (isAr) "رابط ضعيفة HTTPS (32-48 kbps)" else "Low URL HTTPS") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = epLowBitrate, onValueChange = { epLowBitrate = it.filter(Char::isDigit).take(3) }, label = { Text("kbps") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = epLowMb, onValueChange = { epLowMb = it.filter { c -> c.isDigit() || c == '.' }.take(6) }, label = { Text(if (isAr) "الحجم MB" else "Size MB") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = epMedUrl, onValueChange = { epMedUrl = it }, label = { Text(if (isAr) "رابط متوسطة HTTPS (64-96 kbps)" else "Medium URL HTTPS") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = epMedBitrate, onValueChange = { epMedBitrate = it.filter(Char::isDigit).take(3) }, label = { Text("kbps") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = epMedMb, onValueChange = { epMedMb = it.filter { c -> c.isDigit() || c == '.' }.take(6) }, label = { Text(if (isAr) "الحجم MB" else "Size MB") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = epHighUrl, onValueChange = { epHighUrl = it }, label = { Text(if (isAr) "رابط عالية HTTPS (128-192+ kbps)" else "High URL HTTPS") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = epHighBitrate, onValueChange = { epHighBitrate = it.filter(Char::isDigit).take(3) }, label = { Text("kbps") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = epHighMb, onValueChange = { epHighMb = it.filter { c -> c.isDigit() || c == '.' }.take(6) }, label = { Text(if (isAr) "الحجم MB" else "Size MB") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = epLicense, onValueChange = { epLicense = it }, label = { Text(if (isAr) "الترخيص والحقوق" else "License Info") }, modifier = Modifier.fillMaxWidth())
                        verifyStatus?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = if (msg.contains("✗") || (!msg.contains("✓") && !msg.contains("جاري") && !msg.contains("Checking"))) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isAr) "السماح بالتنزيل دون إنترنت" else "Allow Offline Download")
                            Switch(checked = epDownloadAllowed, onCheckedChange = { epDownloadAllowed = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isAr) "ترخيص موثق ومطابق" else "License Verified")
                            Switch(checked = epLicenseVerified, onCheckedChange = { epLicenseVerified = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    verifyStatus = if (isAr) "جاري فحص الروابط..." else "Checking URLs..."
                                    scope.launch {
                                        val checks = buildList {
                                            if (epAudioUrl.isNotBlank()) add((if (isAr) "أساسي" else "Primary") to epAudioUrl.trim())
                                            if (epLowUrl.isNotBlank()) add((if (isAr) "ضعيفة" else "Low") to epLowUrl.trim())
                                            if (epMedUrl.isNotBlank()) add((if (isAr) "متوسطة" else "Med") to epMedUrl.trim())
                                            if (epHighUrl.isNotBlank()) add((if (isAr) "عالية" else "High") to epHighUrl.trim())
                                        }
                                        if (checks.isEmpty()) {
                                            verifyStatus = if (isAr) "✗ أدخل رابطاً واحداً على الأقل" else "✗ Enter at least one URL"
                                            return@launch
                                        }
                                        val summary = checks.map { (label, url) ->
                                            val (ok, _) = radioController.downloadManager.verifyRemoteAudioUrl(url)
                                            if (ok) "✓ $label" else "✗ $label"
                                        }
                                        verifyStatus = summary.joinToString(" • ")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "فحص الروابط" else "Verify URLs")
                            }
                            Button(
                                onClick = {
                                    if (isSavingEpisode) return@Button
                                    if (epTitleAr.isBlank() && epTitleEn.isBlank()) {
                                        verifyStatus = if (isAr) "أدخل عنوان الحلقة أولاً" else "Enter episode title first"
                                        return@Button
                                    }
                                    val stCat = stations.firstOrNull { it.id == selectedStationId }?.category ?: RadioCategory.QURAN.key
                                    val sizeBytes = ((epEstMb.toDoubleOrNull() ?: 5.0) * 1024.0 * 1024.0).toLong()
                                    val lowBytes = ((epLowMb.toDoubleOrNull() ?: 0.0) * 1024.0 * 1024.0).toLong()
                                    val medBytes = ((epMedMb.toDoubleOrNull() ?: 0.0) * 1024.0 * 1024.0).toLong()
                                    val highBytes = ((epHighMb.toDoubleOrNull() ?: 0.0) * 1024.0 * 1024.0).toLong()
                                    val safeVerified = if (verifyStatus?.contains("✗") == true) false else epLicenseVerified
                                    isSavingEpisode = true
                                    radioController.saveEpisodeAdmin(
                                        RadioEpisodeDoc(
                                            id = epId,
                                            stationId = selectedStationId,
                                            titleAr = epTitleAr,
                                            titleEn = epTitleEn,
                                            reciterNameAr = epReciterAr,
                                            reciterNameEn = epReciterEn,
                                            surahNumber = epSurahNum.toLongOrNull() ?: 0L,
                                            ayahInfo = epAyahInfo,
                                            category = stCat,
                                            audioUrl = epAudioUrl.trim(),
                                            estimatedSizeBytes = sizeBytes,
                                            sortOrder = (stationEpisodes.size + 1).toLong(),
                                            downloadAllowed = epDownloadAllowed,
                                            licenseInfo = epLicense,
                                            licenseVerified = safeVerified,
                                            published = true,
                                            lowQualityUrl = epLowUrl.trim(),
                                            mediumQualityUrl = epMedUrl.trim(),
                                            highQualityUrl = epHighUrl.trim(),
                                            lowBitrate = if (epLowUrl.isNotBlank()) epLowBitrate.toLongOrNull()?.coerceIn(32L, 64L) ?: 40L else 0L,
                                            mediumBitrate = if (epMedUrl.isNotBlank()) epMedBitrate.toLongOrNull()?.coerceIn(48L, 112L) ?: 64L else 0L,
                                            highBitrate = if (epHighUrl.isNotBlank()) epHighBitrate.toLongOrNull()?.coerceIn(96L, 320L) ?: 128L else 0L,
                                            lowSizeBytes = if (epLowUrl.isNotBlank()) lowBytes else 0L,
                                            mediumSizeBytes = if (epMedUrl.isNotBlank()) medBytes else 0L,
                                            highSizeBytes = if (epHighUrl.isNotBlank()) highBytes else 0L,
                                            audioFormat = epAudioFormat
                                        ),
                                        isAr
                                    ) { ok ->
                                        isSavingEpisode = false
                                        if (ok) {
                                            epId = ""; epTitleAr = ""; epTitleEn = ""; epAudioUrl = ""
                                            epLowUrl = ""; epMedUrl = ""; epHighUrl = ""
                                            epLowMb = ""; epMedMb = ""; epHighMb = ""
                                            epAudioFormat = "mp3"; verifyStatus = null
                                        }
                                    }
                                },
                                enabled = !isSavingEpisode,
                                modifier = Modifier.weight(1f).testTag("admin_radio_save_ep_btn")
                            ) {
                                if (isSavingEpisode) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(if (isAr) "حفظ الحلقة" else "Save Episode")
                            }
                        }
                    }
                }
            }

            item {
                Text(if (isAr) "ترتيب قائمة التشغيل (${stationEpisodes.size})" else "Playlist Order (${stationEpisodes.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            itemsIndexed(stationEpisodes, key = { _, e -> e.id }) { idx, ep ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Row(Modifier.padding(10.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            val qTags = buildList {
                                if (ep.lowQualityUrl.isNotBlank()) add(if (isAr) "ضعيفة" else "Low")
                                if (ep.mediumQualityUrl.isNotBlank()) add(if (isAr) "متوسطة" else "Med")
                                if (ep.highQualityUrl.isNotBlank()) add(if (isAr) "عالية" else "High")
                            }
                            Text("${idx + 1}. ${if (isAr) ep.titleAr else ep.titleEn}", fontWeight = FontWeight.Bold)
                            Text(
                                text = "${if (isAr) ep.reciterNameAr else ep.reciterNameEn} • ${ep.audioFormat.uppercase()} • ${if (ep.downloadAllowed) "قابل للتنزيل" else "بث فقط"}" +
                                    if (qTags.isNotEmpty()) " • [${qTags.joinToString("/")}]" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            val st = stations.firstOrNull { it.id == ep.stationId }
                            if (st != null) radioController.playEpisode(ep, st, isAr)
                        }) { Icon(Icons.Filled.PlayArrow, contentDescription = "Test Play", tint = MaterialTheme.colorScheme.primary) }
                        IconButton(enabled = idx > 0, onClick = {
                            val reordered = stationEpisodes.toMutableList().apply { val tmp = removeAt(idx); add(idx - 1, tmp) }
                            radioController.reorderEpisodesAdmin(selectedStationId, reordered, isAr)
                        }) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move Up") }
                        IconButton(enabled = idx < stationEpisodes.lastIndex, onClick = {
                            val reordered = stationEpisodes.toMutableList().apply { val tmp = removeAt(idx); add(idx + 1, tmp) }
                            radioController.reorderEpisodesAdmin(selectedStationId, reordered, isAr)
                        }) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move Down") }
                        IconButton(onClick = {
                            epId = ep.id; selectedStationId = ep.stationId
                            epTitleAr = ep.titleAr; epTitleEn = ep.titleEn
                            epReciterAr = ep.reciterNameAr; epReciterEn = ep.reciterNameEn
                            epSurahNum = ep.surahNumber.toString(); epAyahInfo = ep.ayahInfo
                            epAudioUrl = ep.audioUrl; epDownloadAllowed = ep.downloadAllowed
                            epLicense = ep.licenseInfo; epLicenseVerified = ep.licenseVerified
                            epAudioFormat = ep.audioFormat.ifBlank { "mp3" }
                            epEstMb = if (ep.estimatedSizeBytes > 0L) String.format(java.util.Locale.US, "%.1f", ep.estimatedSizeBytes / (1024.0 * 1024.0)) else "5"
                            epLowUrl = ep.lowQualityUrl; epMedUrl = ep.mediumQualityUrl; epHighUrl = ep.highQualityUrl
                            epLowBitrate = if (ep.lowBitrate > 0L) ep.lowBitrate.toString() else "40"
                            epMedBitrate = if (ep.mediumBitrate > 0L) ep.mediumBitrate.toString() else "64"
                            epHighBitrate = if (ep.highBitrate > 0L) ep.highBitrate.toString() else "128"
                            epLowMb = if (ep.lowSizeBytes > 0L) String.format(java.util.Locale.US, "%.1f", ep.lowSizeBytes / (1024.0 * 1024.0)) else ""
                            epMedMb = if (ep.mediumSizeBytes > 0L) String.format(java.util.Locale.US, "%.1f", ep.mediumSizeBytes / (1024.0 * 1024.0)) else ""
                            epHighMb = if (ep.highSizeBytes > 0L) String.format(java.util.Locale.US, "%.1f", ep.highSizeBytes / (1024.0 * 1024.0)) else ""
                            verifyStatus = null
                        }) { Icon(Icons.Filled.Edit, contentDescription = null) }
                        IconButton(
                            onClick = { pendingDeleteEpisode = ep },
                            modifier = Modifier.testTag("admin_delete_episode_${ep.id}")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف الحلقة" else "Delete episode", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    pendingDeleteStation?.let { st ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) st.nameAr else st.nameEn.ifBlank { st.nameAr },
            onConfirm = {
                radioController.deleteStationAdmin(st.id, st.nameAr, isAr)
                pendingDeleteStation = null
            },
            onDismiss = { pendingDeleteStation = null }
        )
    }

    pendingDeleteEpisode?.let { ep ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) ep.titleAr else ep.titleEn.ifBlank { ep.titleAr },
            onConfirm = {
                radioController.deleteEpisodeAdmin(ep.id, ep.titleAr, isAr)
                pendingDeleteEpisode = null
            },
            onDismiss = { pendingDeleteEpisode = null }
        )
    }
}
