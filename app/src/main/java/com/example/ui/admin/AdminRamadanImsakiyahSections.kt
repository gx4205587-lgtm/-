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
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PrayerCalcMethod
import com.example.model.CityPrayerSettings
import com.example.model.ImsakiyahCalculator
import com.example.model.RamadanCountdownCalculator
import com.example.ui.MainViewModel
import com.example.ui.RamadanCountdownCard
import com.example.ui.UiState
import com.example.ui.appStrings

@Composable
fun AdminRamadanCountdownSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val configUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val config = (configUi as? UiState.Success)?.data
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()

    val autoRamadan = remember(activeCity.timeZoneId) {
        RamadanCountdownCalculator.calculate(timeZoneId = activeCity.timeZoneId)
    }
    var ramadanStart by remember(config) { mutableStateOf(config?.ramadanStartDate.orEmpty()) }
    var ramadanEnd by remember(config) { mutableStateOf(config?.ramadanEndDate.orEmpty()) }
    var ramadanConfirmed by remember(config) { mutableStateOf(config?.ramadanConfirmed == true) }
    var ramadanError by remember { mutableStateOf<String?>(null) }

    val previewInfo = remember(ramadanStart, ramadanEnd, ramadanConfirmed, activeCity.timeZoneId) {
        RamadanCountdownCalculator.calculate(
            nowMillis = System.currentTimeMillis(),
            timeZoneId = activeCity.timeZoneId,
            adminStartDateIso = ramadanStart.trim(),
            adminEndDateIso = ramadanEnd.trim(),
            adminConfirmed = ramadanConfirmed
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Card Preview
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Visibility, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    if (isAr) "معاينة حيّة لبطاقة العداد على الصفحة الرئيسية" else "Live Preview on Home Screen",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        item {
            RamadanCountdownCard(
                info = previewInfo,
                isArabic = isAr,
                onOpenKhatmah = {},
                onHideCard = {},
                onOpenImsakiyah = {}
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (isAr) "إدارة موعد بداية ونهاية شهر رمضان" else "Manage Ramadan Start & End Dates",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (isAr) "التاريخ الهجري التقديري التلقائي: ${autoRamadan.targetHijriAr} • ${autoRamadan.targetStartIso}"
                        else "Auto Hijri Estimate: ${autoRamadan.targetHijriEn} • ${autoRamadan.targetStartIso}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = ramadanStart,
                        onValueChange = { ramadanStart = it; ramadanError = null },
                        label = { Text(if (isAr) "تاريخ البداية (YYYY-MM-DD — فارغ للتلقائي)" else "Start Date (YYYY-MM-DD — blank for auto)") },
                        placeholder = { Text(autoRamadan.targetStartIso) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_ramadan_start_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val base = ramadanStart.ifBlank { autoRamadan.targetStartIso }
                                ramadanStart = RamadanCountdownCalculator.shiftIsoDate(base, -1)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isAr) "-1 يوم" else "-1 Day", style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(
                            onClick = {
                                val base = ramadanStart.ifBlank { autoRamadan.targetStartIso }
                                ramadanStart = RamadanCountdownCalculator.shiftIsoDate(base, 1)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isAr) "+1 يوم" else "+1 Day", style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(
                            onClick = { ramadanStart = ""; ramadanEnd = ""; ramadanConfirmed = false; ramadanError = null },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isAr) "تلقائي" else "Auto", style = MaterialTheme.typography.labelSmall) }
                    }
                    OutlinedTextField(
                        value = ramadanEnd,
                        onValueChange = { ramadanEnd = it; ramadanError = null },
                        label = { Text(if (isAr) "تاريخ نهاية رمضان (اختياري YYYY-MM-DD)" else "End Date (Optional YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (isAr) "تم الإعلان الرسمي عن دخول الشهر" else "Officially Confirmed Date",
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (isAr) "عند الإيقاف يظهر للمستخدمين كتاريخ تقديري قابل للتعديل."
                                else "When off, users see it clearly labeled as estimated.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = ramadanConfirmed,
                            onCheckedChange = { ramadanConfirmed = it },
                            modifier = Modifier.testTag("admin_ramadan_confirmed_switch")
                        )
                    }
                    ramadanError?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = {
                            if (!RamadanCountdownCalculator.isValidIsoDateOrEmpty(ramadanStart) ||
                                !RamadanCountdownCalculator.isValidIsoDateOrEmpty(ramadanEnd)
                            ) {
                                ramadanError = if (isAr) "صيغة التاريخ يجب أن تكون YYYY-MM-DD" else "Use YYYY-MM-DD format"
                            } else {
                                viewModel.saveRamadanConfigAdmin(ramadanStart.trim(), ramadanEnd.trim(), ramadanConfirmed)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_ramadan_btn")
                    ) {
                        Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "حفظ ونشر موعد رمضان" else "Save & Publish Ramadan Date")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminRamadanImsakiyahSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val configUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val config = (configUi as? UiState.Success)?.data
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()

    var imsakMethodId by remember(config) { mutableStateOf(config?.imsakiyahApprovedMethodId.orEmpty()) }
    var imsakOffset by remember(config) { mutableIntStateOf((config?.imsakOffsetMinutes ?: 10L).toInt().coerceIn(5, 25)) }
    var imsakApproved by remember(config) { mutableStateOf(config?.imsakiyahMethodApproved == true) }
    var imsakNoteAr by remember(config) { mutableStateOf(config?.imsakiyahMethodNoteAr.orEmpty()) }
    var imsakNoteEn by remember(config) { mutableStateOf(config?.imsakiyahMethodNoteEn.orEmpty()) }

    val previewSchedule = remember(activeCity, imsakMethodId, imsakOffset, imsakApproved, config?.ramadanStartDate) {
        val effectiveMethod = imsakMethodId.ifBlank { activeCity.defaultMethodId }
        ImsakiyahCalculator.generateSchedule(
            city = activeCity,
            settings = CityPrayerSettings(calcMethodId = effectiveMethod),
            imsakMinutesBeforeFajr = imsakOffset,
            adminStartDateIso = config?.ramadanStartDate.orEmpty(),
            adminEndDateIso = config?.ramadanEndDate.orEmpty(),
            adminConfirmed = config?.ramadanConfirmed == true,
            adminMethodApproved = imsakApproved
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (isAr) "مراجعة واعتماد إعدادات إمساكية رمضان" else "Ramadan Imsakiyah Method Approval",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (isAr) "تُحسب مواقيت الإمساكية فلكياً من إحداثيات كل مدينة دون إدخال أوقات عشوائية."
                        else "All Imsakiyah times are calculated astronomically from city coordinates (no random manual times).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = imsakMethodId.isEmpty(),
                            onClick = { imsakMethodId = "" },
                            label = { Text(if (isAr) "حسب الدولة (تلقائي)" else "City Default", style = MaterialTheme.typography.labelSmall) }
                        )
                        PrayerCalcMethod.entries.forEach { method ->
                            FilterChip(
                                selected = imsakMethodId == method.id,
                                onClick = { imsakMethodId = method.id },
                                label = { Text(if (isAr) method.nameAr else method.nameEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (isAr) "دقائق الإمساك قبل الفجر" else "Imsak Lead Before Fajr",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { imsakOffset = (imsakOffset - 1).coerceIn(5, 25) }) { Icon(Icons.Filled.Remove, null) }
                            Text(if (isAr) "$imsakOffset د" else "${imsakOffset}m", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { imsakOffset = (imsakOffset + 1).coerceIn(5, 25) }) { Icon(Icons.Filled.Add, null) }
                        }
                    }
                    OutlinedTextField(
                        value = imsakNoteAr,
                        onValueChange = { imsakNoteAr = it },
                        label = { Text(if (isAr) "مرجع الجهة المعتمدة (عربي)" else "Authority Note (AR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = imsakNoteEn,
                        onValueChange = { imsakNoteEn = it },
                        label = { Text("Authority Note (EN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (isAr) "تمت مراجعة واعتماد طريقة الحساب" else "Method Reviewed & Approved",
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = imsakApproved,
                            onCheckedChange = { imsakApproved = it },
                            modifier = Modifier.testTag("admin_imsakiyah_approved_switch")
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.saveImsakiyahConfigAdmin(
                                approvedMethodId = imsakMethodId,
                                imsakOffsetMinutes = imsakOffset,
                                approved = imsakApproved,
                                noteAr = imsakNoteAr,
                                noteEn = imsakNoteEn
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_imsakiyah_btn")
                    ) {
                        Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "حفظ واعتماد ونشر الإمساكية" else "Save, Approve & Publish")
                    }
                }
            }
        }

        // Live preview of first 3 days of Ramadan for the active city
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isAr) "معاينة أول ٣ أيام (${activeCity.nameAr} • ${previewSchedule.methodNameAr})"
                        else "Preview First 3 Days (${activeCity.nameEn} • ${previewSchedule.methodNameEn})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    previewSchedule.days.take(3).forEach { row ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (isAr) "يوم ${row.dayNumber}" else "Day ${row.dayNumber}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("${if (isAr) "إمساك" else "Imsak"} ${row.imsak}", style = MaterialTheme.typography.labelSmall)
                                Text("${if (isAr) "فجر" else "Fajr"} ${row.fajr}", style = MaterialTheme.typography.labelSmall)
                                Text("${if (isAr) "مغرب" else "Iftar"} ${row.maghrib}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
