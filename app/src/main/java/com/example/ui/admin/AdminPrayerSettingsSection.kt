package com.example.ui.admin

import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AsrMadhab
import com.example.data.LocalTimeEngine
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerCalcMethod
import com.example.model.CityPrayerSettings
import com.example.model.HighLatitudeRule
import com.example.model.WorldCity
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.appStrings
import java.util.Calendar

@Composable
fun AdminPrayerSettingsSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val configUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val config = (configUi as? UiState.Success)?.data
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val currentHijriOffset by viewModel.hijriDayOffset.collectAsStateWithLifecycle()

    var methodId by remember(config) { mutableStateOf(config?.defaultPrayerMethodId?.ifBlank { "makkah" } ?: "makkah") }
    var madhabId by remember(config) { mutableStateOf(config?.defaultAsrMadhabId?.ifBlank { "shafi" } ?: "shafi") }
    var highLatId by remember(config) { mutableStateOf(config?.defaultHighLatRuleId?.ifBlank { "auto" } ?: "auto") }
    var fajrOffset by remember(config) { mutableIntStateOf((config?.defaultFajrOffset ?: 0L).toInt().coerceIn(-30, 30)) }
    var maghribOffset by remember(config) { mutableIntStateOf((config?.defaultMaghribOffset ?: 0L).toInt().coerceIn(-30, 30)) }
    var hijriOffsetDraft by remember(config, currentHijriOffset) {
        mutableIntStateOf((config?.hijriDayOffset?.toInt() ?: currentHijriOffset).coerceIn(-2, 2))
    }

    var defaultReciter by remember(config) { mutableStateOf(config?.defaultReciterId ?: "ar.alafasy") }
    var defaultTafsir by remember(config) { mutableStateOf(config?.defaultTafsirId ?: "ar.muyassar") }
    var annAr by remember(config) { mutableStateOf(config?.announcementAr ?: "") }
    var annEn by remember(config) { mutableStateOf(config?.announcementEn ?: "") }
    var maintenance by remember(config) { mutableStateOf(config?.maintenanceMode ?: false) }
    var isSavingHijri by remember { mutableStateOf(false) }
    var isSavingConfig by remember { mutableStateOf(false) }

    var testDateCal by remember {
        mutableStateOf(Calendar.getInstance(LocalTimeEngine.resolveTimeZone("Asia/Aden")))
    }
    var testDateMode by remember { mutableIntStateOf(0) } // 0=Today, 1=Winter Dec 21, 2=Spring Mar 21, 3=Summer Jun 21, 4=Autumn Sep 22

    val previewCities = remember {
        val targetIds = listOf(
            "mukalla",
            "ye_hadramawt_ash_shihr",
            "ye_hadramawt_tarim",
            "ye_hadramawt_seiyun",
            "ye_hadramawt_al_qatn",
            "ye_hadramawt_dawan",
            "ye_hadramawt_al_abr",
            "ye_hadramawt_thamud",
            "ye_hadramawt_rumah"
        )
        targetIds.mapNotNull { id ->
            com.example.data.HadramawtRegionsDatabase.allRegions.firstOrNull { it.id == id }
        }
    }

    val activeTestYear = testDateCal.get(Calendar.YEAR)
    val activeTestMonth = testDateCal.get(Calendar.MONTH)
    val activeTestDay = testDateCal.get(Calendar.DAY_OF_MONTH)

    val previewSettings = remember(methodId, madhabId, highLatId, fajrOffset, maghribOffset) {
        CityPrayerSettings(
            calcMethodId = methodId,
            asrMadhabId = madhabId,
            highLatRuleId = highLatId,
            fajrOffset = fajrOffset,
            maghribOffset = maghribOffset
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Schedule, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isAr) "الإعدادات العالمية الافتراضية لمواقيت الصلاة" else "Global Default Prayer Settings",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        if (isAr) "تُطبّق كمرجع افتراضي موحّد مع بقاء الحساب فلكياً دقيقاً لكل مدينة وفق إحداثياتها."
                        else "Applied as the global default reference while preserving exact astronomical calculations per city.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(if (isAr) "طريقة الحساب الافتراضية:" else "Default Calculation Method:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerCalcMethod.entries.forEach { method ->
                            FilterChip(
                                selected = methodId == method.id,
                                onClick = { methodId = method.id },
                                label = { Text(if (isAr) method.nameAr else method.nameEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(if (isAr) "مذهب حساب صلاة العصر:" else "Asr Juristic Madhab:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsrMadhab.entries.forEach { m ->
                            FilterChip(
                                selected = madhabId == m.id,
                                onClick = { madhabId = m.id },
                                label = { Text(if (isAr) m.nameAr else m.nameEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(if (isAr) "معالجة خطوط العرض المرتفعة:" else "High-Latitude Rule:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HighLatitudeRule.entries.forEach { rule ->
                            FilterChip(
                                selected = highLatId == rule.id,
                                onClick = { highLatId = rule.id },
                                label = { Text(if (isAr) rule.nameAr else rule.nameEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "تعديل دقائق الفجر الافتراضي" else "Default Fajr Offset (min)", style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { fajrOffset = (fajrOffset - 1).coerceIn(-30, 30) }) { Icon(Icons.Filled.Remove, null) }
                            Text("${if (fajrOffset > 0) "+" else ""}$fajrOffset", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { fajrOffset = (fajrOffset + 1).coerceIn(-30, 30) }) { Icon(Icons.Filled.Add, null) }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "تعديل دقائق المغرب الافتراضي" else "Default Maghrib Offset (min)", style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { maghribOffset = (maghribOffset - 1).coerceIn(-30, 30) }) { Icon(Icons.Filled.Remove, null) }
                            Text("${if (maghribOffset > 0) "+" else ""}$maghribOffset", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { maghribOffset = (maghribOffset + 1).coerceIn(-30, 30) }) { Icon(Icons.Filled.Add, null) }
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.savePrayerDefaultsAdmin(
                                defaultMethodId = methodId,
                                defaultAsrMadhabId = madhabId,
                                defaultHighLatRuleId = highLatId,
                                defaultFajrOffset = fajrOffset,
                                defaultMaghribOffset = maghribOffset
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_prayer_defaults_btn")
                    ) {
                        Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "حفظ ونشر إعدادات الصلاة فوراً" else "Save & Publish Prayer Defaults")
                    }
                }
            }
        }

        // Official Hijri Calendar Adjustment (-2..+2 days) synced to local DataStore
        item {
            val hijriPreview = remember(hijriOffsetDraft, activeCity.timeZoneId) {
                val cal = Calendar.getInstance(LocalTimeEngine.resolveTimeZone(activeCity.timeZoneId))
                LocalTimeEngine.computeHijri(cal, hijriOffsetDraft)
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("admin_hijri_offset_card")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isAr) "ضبط التاريخ الهجري الرسمي (الرؤية)" else "Official Hijri Date Offset",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        if (isAr) "يعتمد التطبيق على ساعة الجهاز وتقويم أم القرى محلياً دون إنترنت؛ يمكنك تعديل اليوم الهجري (±2) لمطابقة الإعلان الرسمي."
                        else "App computes dates offline using device clock & Umm al-Qura calendar; adjust ±2 days to match official sighting.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                if (isAr) "معاينة التاريخ الهجري الآن:" else "Live Hijri preview:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (isAr) hijriPreview.formattedAr() else hijriPreview.formattedEn(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { hijriOffsetDraft = (hijriOffsetDraft - 1).coerceIn(-2, 2) },
                                modifier = Modifier.testTag("admin_hijri_offset_minus")
                            ) { Icon(Icons.Filled.Remove, if (isAr) "إنقاص يوم" else "Decrease day") }
                            Text(
                                text = "${if (hijriOffsetDraft > 0) "+" else ""}$hijriOffsetDraft",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { hijriOffsetDraft = (hijriOffsetDraft + 1).coerceIn(-2, 2) },
                                modifier = Modifier.testTag("admin_hijri_offset_plus")
                            ) { Icon(Icons.Filled.Add, if (isAr) "زيادة يوم" else "Increase day") }
                        }
                    }
                    Button(
                        onClick = {
                            if (isSavingHijri) return@Button
                            isSavingHijri = true
                            viewModel.saveHijriDayOffsetAdmin(hijriOffsetDraft, context = context) {
                                isSavingHijri = false
                            }
                        },
                        enabled = !isSavingHijri,
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_hijri_offset_btn")
                    ) {
                        if (isSavingHijri) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "حفظ ونشر ضبط التاريخ الهجري" else "Save & Publish Hijri Offset")
                    }
                }
            }
        }

        // Live Astronomical Comparison & Date Tester across Hadhramaut regions
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .testTag("admin_hadramawt_comparison_card")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Visibility, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            if (isAr) "مقارنة مواقيت مناطق حضرموت واختبار التواريخ" else "Hadhramaut Region Comparison & Date Tester",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        if (isAr) "تنبيه: الفروقات الخاصة بكل منطقة تُعدّل من قسم «المدن ومناطق حضرموت» ولا تؤثر على بقية المناطق."
                        else "Note: Per-region minute offsets are edited in Cities & Hadhramaut Manager and never overwrite other regions.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val datePresets = listOf(
                        0 to (if (isAr) "اليوم" else "Today"),
                        1 to (if (isAr) "شتاء (21 ديس)" else "Winter Dec 21"),
                        2 to (if (isAr) "ربيع (21 مار)" else "Spring Mar 21"),
                        3 to (if (isAr) "صيف (21 يون)" else "Summer Jun 21"),
                        4 to (if (isAr) "خريف (22 سب)" else "Autumn Sep 22")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        datePresets.forEach { (mode, label) ->
                            FilterChip(
                                selected = testDateMode == mode,
                                onClick = {
                                    testDateMode = mode
                                    val tz = LocalTimeEngine.resolveTimeZone("Asia/Aden")
                                    val cal = Calendar.getInstance(tz)
                                    when (mode) {
                                        1 -> cal.set(cal.get(Calendar.YEAR), Calendar.DECEMBER, 21)
                                        2 -> cal.set(cal.get(Calendar.YEAR), Calendar.MARCH, 21)
                                        3 -> cal.set(cal.get(Calendar.YEAR), Calendar.JUNE, 21)
                                        4 -> cal.set(cal.get(Calendar.YEAR), Calendar.SEPTEMBER, 22)
                                    }
                                    testDateCal = cal
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    val activeDateLabel = remember(activeTestYear, activeTestMonth, activeTestDay) {
                        "$activeTestYear-%02d-%02d".format(java.util.Locale.US, activeTestMonth + 1, activeTestDay)
                    }
                    Text(
                        text = if (isAr) "تاريخ الاختبار: $activeDateLabel • التوقيت: Asia/Aden (UTC+3)"
                        else "Test date: $activeDateLabel • TZ: Asia/Aden (UTC+3)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    previewCities.forEach { city ->
                        val times = remember(city, previewSettings, activeTestYear, activeTestMonth, activeTestDay, hijriOffsetDraft) {
                            OfflinePrayerCalculator.calculateForCity(
                                city = city,
                                settings = previewSettings,
                                year = activeTestYear,
                                month0Based = activeTestMonth,
                                dayOfMonth = activeTestDay,
                                hijriDayOffset = hijriOffsetDraft
                            )
                        }
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "${if (isAr) city.nameAr else city.nameEn}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "${"%.2f".format(java.util.Locale.US, city.latitude)}, ${"%.2f".format(java.util.Locale.US, city.longitude)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${if (isAr) "فجر" else "Fajr"} ${times.fajr}", style = MaterialTheme.typography.labelSmall)
                                    Text("${if (isAr) "شروق" else "Sun"} ${times.sunrise}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${if (isAr) "ظهر" else "Dhr"} ${times.dhuhr}", style = MaterialTheme.typography.labelSmall)
                                    Text("${if (isAr) "عصر" else "Asr"} ${times.asr}", style = MaterialTheme.typography.labelSmall)
                                    Text("${if (isAr) "مغرب" else "Mgh"} ${times.maghrib}", style = MaterialTheme.typography.labelSmall)
                                    Text("${if (isAr) "عشاء" else "Ish"} ${times.isha}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // General App Config (preserved from legacy tab)
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (isAr) "إعدادات عامة والتنبيه العلوي" else "General App Config & Top Banner",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(value = defaultReciter, onValueChange = { defaultReciter = it }, label = { Text("Default Reciter Edition") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = defaultTafsir, onValueChange = { defaultTafsir = it }, label = { Text("Default Tafsir Edition") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = annAr, onValueChange = { annAr = it }, label = { Text(if (isAr) "شريط تنبيه علوي (عربي)" else "Top Banner (AR)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = annEn, onValueChange = { annEn = it }, label = { Text("Top Banner (English)") }, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "وضع الصيانة / Maintenance Mode" else "Maintenance Mode")
                        Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                    }
                    Button(
                        onClick = {
                            if (isSavingConfig) return@Button
                            isSavingConfig = true
                            viewModel.saveAppConfigAdmin(defaultReciter, defaultTafsir, annAr, annEn, maintenance) {
                                isSavingConfig = false
                            }
                        },
                        enabled = !isSavingConfig,
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_config_btn")
                    ) {
                        if (isSavingConfig) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(strings.saveBtn)
                    }
                }
            }
        }
    }
}
