package com.example.ui.admin

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import com.example.model.AdminSuiteValidator
import com.example.model.IslamicEventDoc
import com.example.model.IslamicEventPresets
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.appStrings

@Composable
fun AdminIslamicCalendarSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val eventsUi by viewModel.islamicEventsState.collectAsStateWithLifecycle()
    val events = (eventsUi as? UiState.Success)?.data.orEmpty()

    var editingId by remember { mutableStateOf("") }
    var titleAr by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var descAr by remember { mutableStateOf("") }
    var descEn by remember { mutableStateOf("") }
    var hijriMonth by remember { mutableIntStateOf(1) }
    var hijriDay by remember { mutableIntStateOf(1) }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("general") }
    var linkedSeasonKey by remember { mutableStateOf("") }
    var notifyDays by remember { mutableIntStateOf(1) }
    var published by remember { mutableStateOf(true) }
    var formError by remember { mutableStateOf<String?>(null) }
    var previewEvent by remember { mutableStateOf<IslamicEventDoc?>(null) }
    var pendingDeleteEvent by remember { mutableStateOf<IslamicEventDoc?>(null) }

    fun resetForm() {
        editingId = ""; titleAr = ""; titleEn = ""; descAr = ""; descEn = ""
        hijriMonth = 1; hijriDay = 1; startDate = ""; endDate = ""
        category = "general"; linkedSeasonKey = ""; notifyDays = 1; published = true; formError = null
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
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (editingId.isNotBlank()) (if (isAr) "تعديل مناسبة إسلامية" else "Edit Islamic Event")
                                else (if (isAr) "إضافة مناسبة إلى التقويم الإسلامي" else "Add Islamic Calendar Event"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (events.isEmpty()) {
                            OutlinedButton(
                                onClick = { viewModel.seedDefaultEventsAdmin() },
                                modifier = Modifier.testTag("admin_seed_events_btn")
                            ) {
                                Text(if (isAr) "تحميل الأساسية" else "Seed", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = titleAr,
                        onValueChange = { titleAr = it; formError = null },
                        label = { Text(if (isAr) "اسم المناسبة (عربي)" else "Event Title (AR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_event_title_ar")
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it; formError = null },
                        label = { Text("Event Title (EN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descAr,
                        onValueChange = { descAr = it },
                        label = { Text(if (isAr) "وصف وفضل المناسبة (عربي)" else "Description (AR)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descEn,
                        onValueChange = { descEn = it },
                        label = { Text("Description (EN)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Hijri Month & Day steppers
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (isAr) "الشهر الهجري" else "Hijri Month", style = MaterialTheme.typography.labelSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { hijriMonth = if (hijriMonth <= 1) 12 else hijriMonth - 1 }) { Icon(Icons.Filled.Remove, null) }
                                    Text("$hijriMonth", fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { hijriMonth = if (hijriMonth >= 12) 1 else hijriMonth + 1 }) { Icon(Icons.Filled.Add, null) }
                                }
                                Text(IslamicEventPresets.hijriMonthName(hijriMonth, isAr), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (isAr) "اليوم الهجري" else "Hijri Day", style = MaterialTheme.typography.labelSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { hijriDay = if (hijriDay <= 1) 30 else hijriDay - 1 }) { Icon(Icons.Filled.Remove, null) }
                                    Text("$hijriDay", fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { hijriDay = if (hijriDay >= 30) 1 else hijriDay + 1 }) { Icon(Icons.Filled.Add, null) }
                                }
                                Text(if (isAr) "تنبيه قبل $notifyDays ي" else "Notify ${notifyDays}d", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IslamicEventPresets.VALID_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(IslamicEventPresets.categoryLabel(cat, isAr), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it; formError = null },
                            label = { Text(if (isAr) "بداية ميلادية (اختياري)" else "Start YYYY-MM-DD") },
                            placeholder = { Text("2027-02-08") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endDate,
                            onValueChange = { endDate = it; formError = null },
                            label = { Text(if (isAr) "نهاية ميلادية" else "End YYYY-MM-DD") },
                            placeholder = { Text("2027-03-09") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = linkedSeasonKey,
                        onValueChange = { linkedSeasonKey = it },
                        label = { Text(if (isAr) "مفتاح الثيم المرتبط (مثال: ramadan / eid_fitr)" else "Linked Theme Key (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "التنبيه قبل المناسبة (أيام)" else "Notify Before (Days)", style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { notifyDays = (notifyDays - 1).coerceIn(0, 30) }) { Icon(Icons.Filled.Remove, null) }
                            Text("$notifyDays", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { notifyDays = (notifyDays + 1).coerceIn(0, 30) }) { Icon(Icons.Filled.Add, null) }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "منشورة للمستخدمين فوراً" else "Published to Users", fontWeight = FontWeight.SemiBold)
                        Switch(checked = published, onCheckedChange = { published = it })
                    }

                    formError?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                previewEvent = IslamicEventDoc(
                                    id = editingId.ifBlank { "preview" },
                                    titleAr = titleAr.ifBlank { "معاينة المناسبة" },
                                    titleEn = titleEn.ifBlank { "Event Preview" },
                                    descriptionAr = descAr,
                                    descriptionEn = descEn,
                                    hijriMonth = hijriMonth.toLong(),
                                    hijriDay = hijriDay.toLong(),
                                    startDate = startDate.trim(),
                                    endDate = endDate.trim(),
                                    category = category,
                                    linkedSeasonKey = linkedSeasonKey.trim(),
                                    published = published,
                                    notifyBeforeDays = notifyDays.toLong()
                                )
                            },
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Icon(Icons.Filled.Visibility, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "معاينة" else "Preview", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = {
                                val doc = IslamicEventDoc(
                                    id = editingId,
                                    titleAr = titleAr.trim(),
                                    titleEn = titleEn.ifBlank { titleAr }.trim(),
                                    descriptionAr = descAr.trim(),
                                    descriptionEn = descEn.trim(),
                                    hijriMonth = hijriMonth.toLong(),
                                    hijriDay = hijriDay.toLong(),
                                    startDate = startDate.trim(),
                                    endDate = endDate.trim(),
                                    category = category,
                                    linkedSeasonKey = linkedSeasonKey.trim(),
                                    published = published,
                                    notifyBeforeDays = notifyDays.toLong()
                                )
                                val err = AdminSuiteValidator.validateEvent(doc)
                                if (err != null) {
                                    formError = err
                                } else {
                                    viewModel.saveIslamicEventAdmin(doc) { ok -> if (ok) resetForm() }
                                }
                            },
                            modifier = Modifier.weight(1.2f).testTag("admin_save_event_btn")
                        ) {
                            Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (published) (if (isAr) "حفظ ونشر" else "Save & Publish") else (if (isAr) "حفظ كمسودة" else "Save Draft"), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (editingId.isNotBlank()) {
                        OutlinedButton(onClick = ::resetForm, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.closeBtn)
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isAr) "المناسبات المسجّلة (${events.size})" else "Islamic Calendar Events (${events.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (events.isNotEmpty()) {
                    TextButton(onClick = { viewModel.seedDefaultEventsAdmin() }) {
                        Text(if (isAr) "استيراد الأساسية" else "Seed Missing", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        items(events, key = { it.id }) { ev ->
            Card(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (isAr) ev.titleAr else ev.titleEn.ifBlank { ev.titleAr }, fontWeight = FontWeight.Bold)
                            Text(
                                "${ev.hijriDay} ${IslamicEventPresets.hijriMonthName(ev.hijriMonth.toInt(), isAr)} • ${IslamicEventPresets.categoryLabel(ev.category, isAr)}" +
                                    if (ev.startDate.isNotBlank()) " • ${ev.startDate}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row {
                            IconButton(onClick = { previewEvent = ev }) {
                                Icon(Icons.Filled.Visibility, contentDescription = "Preview", tint = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = {
                                editingId = ev.id; titleAr = ev.titleAr; titleEn = ev.titleEn
                                descAr = ev.descriptionAr; descEn = ev.descriptionEn
                                hijriMonth = ev.hijriMonth.toInt(); hijriDay = ev.hijriDay.toInt()
                                startDate = ev.startDate; endDate = ev.endDate
                                category = ev.category; linkedSeasonKey = ev.linkedSeasonKey
                                notifyDays = ev.notifyBeforeDays.toInt(); published = ev.published
                                formError = null
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(
                                onClick = { pendingDeleteEvent = ev },
                                modifier = Modifier.testTag("admin_delete_event_${ev.id}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف المناسبة" else "Delete event", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    if (ev.descriptionAr.isNotBlank() || ev.descriptionEn.isNotBlank()) {
                        Text(
                            if (isAr) ev.descriptionAr else ev.descriptionEn.ifBlank { ev.descriptionAr },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = ev.published,
                            onClick = { viewModel.toggleIslamicEventPublishedAdmin(ev, !ev.published) },
                            label = {
                                Text(
                                    if (ev.published) (if (isAr) "منشورة ✓" else "Published ✓")
                                    else (if (isAr) "مسودة" else "Draft"),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                        if (ev.linkedSeasonKey.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text(
                                    text = "Theme: ${ev.linkedSeasonKey}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewEvent?.let { ev ->
        AlertDialog(
            onDismissRequest = { previewEvent = null },
            title = { Text(if (isAr) "معاينة بطاقة المناسبة" else "Event Card Preview") },
            text = {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${ev.hijriDay} ${IslamicEventPresets.hijriMonthName(ev.hijriMonth.toInt(), isAr)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(if (isAr) ev.titleAr else ev.titleEn.ifBlank { ev.titleAr }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (isAr) ev.descriptionAr.ifBlank { "مناسبة إسلامية مباركة" } else ev.descriptionEn.ifBlank { ev.descriptionAr },
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (ev.startDate.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${ev.startDate}${if (ev.endDate.isNotBlank()) " → ${ev.endDate}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewEvent = null }) { Text(strings.closeBtn) }
            }
        )
    }

    pendingDeleteEvent?.let { ev ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) ev.titleAr else ev.titleEn.ifBlank { ev.titleAr },
            onConfirm = {
                viewModel.deleteIslamicEventAdmin(ev.id, ev.titleAr)
                pendingDeleteEvent = null
            },
            onDismiss = { pendingDeleteEvent = null }
        )
    }
}
