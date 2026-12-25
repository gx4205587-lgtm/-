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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.TimeDateFormatter
import com.example.model.AdminSuiteValidator
import com.example.model.AdminUndoHelper
import com.example.model.AnnouncementDoc
import com.example.model.NotificationTargetSection
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.appStrings

@Composable
fun AdminNotificationsSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val announcementsUi by viewModel.announcementsState.collectAsStateWithLifecycle()
    val announcements = (announcementsUi as? UiState.Success)?.data.orEmpty()
    val dispatchLogs by viewModel.adminDispatchLogs.collectAsStateWithLifecycle()

    var editingId by remember { mutableStateOf("") }
    var titleAr by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var bodyAr by remember { mutableStateOf("") }
    var bodyEn by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("general") }
    var audience by remember { mutableStateOf("all") }
    var priority by remember { mutableStateOf("normal") }
    var scheduledDate by remember { mutableStateOf("") }
    var scheduledTime by remember { mutableStateOf("") }
    var targetSection by remember { mutableStateOf(NotificationTargetSection.HOME.id) }
    var imageUrl by remember { mutableStateOf("") }
    var dedupeKey by remember { mutableStateOf("") }
    var published by remember { mutableStateOf(true) }
    var formError by remember { mutableStateOf<String?>(null) }
    var previewDoc by remember { mutableStateOf<AnnouncementDoc?>(null) }
    var pendingDeleteAnn by remember { mutableStateOf<AnnouncementDoc?>(null) }

    fun resetForm() {
        editingId = ""
        titleAr = ""
        titleEn = ""
        bodyAr = ""
        bodyEn = ""
        category = "general"
        audience = "all"
        priority = "normal"
        scheduledDate = ""
        scheduledTime = ""
        targetSection = NotificationTargetSection.HOME.id
        imageUrl = ""
        dedupeKey = ""
        published = true
        formError = null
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (editingId.isNotBlank()) (if (isAr) "تعديل الإشعار" else "Edit Notification")
                            else (if (isAr) "إنشاء إشعار أو تعميم إسلامي" else "Create Notification"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Quick Templates
                    Text(
                        if (isAr) "قوالب جاهزة للمناسبات والتذكير:" else "Quick Templates:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(
                                if (isAr) "سورة الكهف (الجمعة)" else "Friday Al-Kahf",
                                NotificationTargetSection.MUSHAF_KAHF.id,
                                "friday_kahf"
                            ),
                            Triple(
                                if (isAr) "غرة رمضان" else "Ramadan Mubarak",
                                NotificationTargetSection.IMSAKIYAH.id,
                                "ramadan_welcome"
                            ),
                            Triple(
                                if (isAr) "يوم عرفة" else "Day of Arafah",
                                NotificationTargetSection.AZKAR.id,
                                "arafah_fasting"
                            ),
                            Triple(
                                if (isAr) "أذكار المساء" else "Evening Azkar",
                                NotificationTargetSection.AZKAR_EVENING.id,
                                "azkar_evening"
                            )
                        ).forEach { (chipLabel, sec, tplKey) ->
                            FilterChip(
                                selected = dedupeKey == tplKey,
                                onClick = {
                                    dedupeKey = tplKey
                                    targetSection = sec
                                    when (tplKey) {
                                        "friday_kahf" -> {
                                            titleAr = "جمعة مباركة — سورة الكهف"
                                            titleEn = "Blessed Friday — Surah Al-Kahf"
                                            bodyAr = "نور ما بين الجمعتين: اقرأ سورة الكهف وأكثر من الصلاة على النبي ﷺ."
                                            bodyEn = "Recite Surah Al-Kahf today and send abundant Salawat upon the Prophet ﷺ."
                                            category = "daily"
                                            priority = "normal"
                                        }
                                        "ramadan_welcome" -> {
                                            titleAr = "مبارك عليكم شهر رمضان"
                                            titleEn = "Ramadan Mubarak"
                                            bodyAr = "أهلاً بشهر القرآن؛ تصفح إمساكية مدينتك وابدأ خطة الختمة."
                                            bodyEn = "Ramadan is here! Check your local Imsakiyah and start your Khatmah plan."
                                            category = "occasions"
                                            audience = "ramadan_reminders"
                                            priority = "high"
                                        }
                                        "arafah_fasting" -> {
                                            titleAr = "فضل صيام يوم عرفة"
                                            titleEn = "Virtue of the Day of Arafah"
                                            bodyAr = "صيام يوم عرفة أحتسب على الله أن يكفّر السنة التي قبله والسنة التي بعده (صحيح مسلم)."
                                            bodyEn = "Fasting the Day of Arafah expiates the sins of the previous and coming year (Sahih Muslim)."
                                            category = "occasions"
                                            priority = "high"
                                        }
                                        "azkar_evening" -> {
                                            titleAr = "حصّن نفسك بأذكار المساء"
                                            titleEn = "Evening Azkar Reminder"
                                            bodyAr = "أمسينا وأمسى الملك لله والحمد لله؛ بادر لقراءة أذكار المساء."
                                            bodyEn = "Evening has arrived — recite your daily Evening Azkar for peace and protection."
                                            category = "azkar"
                                            priority = "normal"
                                        }
                                    }
                                    formError = null
                                },
                                label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = titleAr,
                        onValueChange = { titleAr = it; formError = null },
                        label = { Text(if (isAr) "العنوان بالعربية" else "Title (AR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_ar")
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it },
                        label = { Text("English Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bodyAr,
                        onValueChange = { bodyAr = it; formError = null },
                        label = { Text(if (isAr) "نص الإشعار بالعربية" else "Body (AR)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bodyEn,
                        onValueChange = { bodyEn = it },
                        label = { Text("English Body") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it; formError = null },
                        label = { Text(if (isAr) "رابط صورة اختياري (https://)" else "Optional HTTPS Image URL") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_notif_image_url")
                    )

                    Text(
                        if (isAr) "الجمهور المستهدف:" else "Target Audience:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "all" to (if (isAr) "الجميع" else "All"),
                            "ar" to (if (isAr) "العربية" else "Arabic"),
                            "en" to "English",
                            "ramadan_reminders" to (if (isAr) "تذكير رمضان" else "Ramadan"),
                            "hifz_users" to (if (isAr) "أهل الحفظ" else "Hifz Users"),
                            "hadramawt_users" to (if (isAr) "حضرموت" else "Hadhramaut")
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = audience == key,
                                onClick = { audience = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        if (isAr) "القسم المستهدف عند النقر (Deep Link):" else "Tap Destination Section:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            NotificationTargetSection.HOME,
                            NotificationTargetSection.MUSHAF_RESUME,
                            NotificationTargetSection.MUSHAF_KAHF,
                            NotificationTargetSection.PRAYER,
                            NotificationTargetSection.AZKAR_MORNING,
                            NotificationTargetSection.AZKAR_EVENING,
                            NotificationTargetSection.HIFZ,
                            NotificationTargetSection.AUDIO,
                            NotificationTargetSection.RADIO,
                            NotificationTargetSection.CALENDAR,
                            NotificationTargetSection.IMSAKIYAH
                        ).forEach { sec ->
                            FilterChip(
                                selected = targetSection == sec.id,
                                onClick = { targetSection = sec.id },
                                label = {
                                    Text(
                                        if (isAr) sec.labelAr else sec.labelEn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "الأولوية:" else "Priority:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        listOf(
                            "low" to (if (isAr) "منخفضة" else "Low"),
                            "normal" to (if (isAr) "عادية" else "Normal"),
                            "high" to (if (isAr) "عاجلة" else "High")
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = priority == key,
                                onClick = { priority = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text(if (isAr) "التصنيف" else "Category") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = scheduledDate,
                            onValueChange = { scheduledDate = it; formError = null },
                            label = { Text(if (isAr) "التاريخ (YYYY-MM-DD)" else "Date YYYY-MM-DD") },
                            placeholder = { Text("2027-02-08") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                        OutlinedTextField(
                            value = scheduledTime,
                            onValueChange = { scheduledTime = it; formError = null },
                            label = { Text(if (isAr) "الوقت (HH:MM)" else "Time HH:MM") },
                            placeholder = { Text("08:30") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "نشر وتفعيل الإشعار" else "Publish Active Notification", fontWeight = FontWeight.SemiBold)
                        Switch(checked = published, onCheckedChange = { published = it })
                    }

                    formError?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                previewDoc = AnnouncementDoc(
                                    id = editingId.ifBlank { "preview" },
                                    titleAr = titleAr.ifBlank { "معاينة عنوان الإشعار" },
                                    titleEn = titleEn.ifBlank { "Notification Title Preview" },
                                    bodyAr = bodyAr.ifBlank { "معاينة نص الإشعار كما سيظهر للمستخدمين داخل التطبيق." },
                                    bodyEn = bodyEn.ifBlank { "Notification body preview as users will see it." },
                                    category = category,
                                    published = published,
                                    targetAudience = audience,
                                    scheduledDate = scheduledDate,
                                    scheduledTime = scheduledTime,
                                    targetSection = targetSection,
                                    imageUrl = imageUrl,
                                    priority = priority
                                )
                            },
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "معاينة" else "Preview", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = {
                                when {
                                    titleAr.isBlank() || bodyAr.isBlank() -> {
                                        formError = if (isAr) "أدخل العنوان والنص العربي" else "Arabic title and body required"
                                    }
                                    !AdminSuiteValidator.isValidIsoDateOrEmpty(scheduledDate) -> {
                                        formError = if (isAr) "صيغة التاريخ يجب أن تكون YYYY-MM-DD" else "Use YYYY-MM-DD format"
                                    }
                                    !AdminUndoHelper.isValidTimeOrEmpty(scheduledTime) -> {
                                        formError = if (isAr) "صيغة الوقت يجب أن تكون HH:MM (مثال 08:30)" else "Use HH:MM format (e.g. 08:30)"
                                    }
                                    !AdminUndoHelper.isValidHttpsUrlOrEmpty(imageUrl) -> {
                                        formError = if (isAr) "رابط الصورة يجب أن يبدأ بـ https://" else "Image URL must start with https://"
                                    }
                                    else -> {
                                        val doc = AnnouncementDoc(
                                            id = editingId,
                                            titleAr = titleAr.trim(),
                                            titleEn = titleEn.ifBlank { titleAr }.trim(),
                                            bodyAr = bodyAr.trim(),
                                            bodyEn = bodyEn.ifBlank { bodyAr }.trim(),
                                            category = category.trim().ifBlank { "general" },
                                            published = published,
                                            targetAudience = audience,
                                            scheduledDate = scheduledDate.trim(),
                                            scheduledTime = scheduledTime.trim(),
                                            targetSection = targetSection,
                                            imageUrl = imageUrl.trim(),
                                            dedupeKey = dedupeKey.trim(),
                                            priority = priority,
                                            cancelled = false
                                        )
                                        viewModel.saveAnnouncementAdmin(doc) { ok -> if (ok) resetForm() }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1.2f).testTag("admin_publish_announcement_btn")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                when {
                                    !published -> if (isAr) "حفظ كمسودة" else "Save Draft"
                                    scheduledDate.isNotBlank() -> if (isAr) "حفظ وجدولة" else "Schedule"
                                    else -> if (isAr) "حفظ ونشر" else "Save & Publish"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    if (editingId.isNotBlank()) {
                        OutlinedButton(onClick = ::resetForm, modifier = Modifier.fillMaxWidth()) { Text(strings.closeBtn) }
                    }
                }
            }
        }

        item {
            Text(
                if (isAr) "الإشعارات والتعاميم (${announcements.size})" else "Notifications (${announcements.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(announcements, key = { it.id }) { a ->
            Card(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(if (isAr) a.titleAr else a.titleEn.ifBlank { a.titleAr }, fontWeight = FontWeight.Bold)
                            Text(
                                if (isAr) a.bodyAr else a.bodyEn.ifBlank { a.bodyAr },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Row {
                            IconButton(onClick = { previewDoc = a }) {
                                Icon(Icons.Filled.Visibility, contentDescription = if (isAr) "معاينة" else "Preview", tint = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = {
                                editingId = a.id
                                titleAr = a.titleAr
                                titleEn = a.titleEn
                                bodyAr = a.bodyAr
                                bodyEn = a.bodyEn
                                category = a.category
                                audience = a.targetAudience.ifBlank { "all" }
                                priority = a.priority.ifBlank { "normal" }
                                scheduledDate = a.scheduledDate
                                scheduledTime = a.scheduledTime
                                targetSection = a.targetSection.ifBlank { NotificationTargetSection.HOME.id }
                                imageUrl = a.imageUrl
                                dedupeKey = a.dedupeKey
                                published = a.published
                                formError = null
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = if (isAr) "تعديل" else "Edit", tint = MaterialTheme.colorScheme.primary)
                            }
                            if (!a.cancelled && a.published) {
                                IconButton(
                                    onClick = { viewModel.cancelAnnouncementAdmin(a) },
                                    modifier = Modifier.testTag("admin_cancel_ann_${a.id}")
                                ) {
                                    Icon(Icons.Filled.Block, contentDescription = if (isAr) "إلغاء الإشعار" else "Cancel", tint = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                            IconButton(
                                onClick = { pendingDeleteAnn = a },
                                modifier = Modifier.testTag("admin_delete_ann_${a.id}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusBadge = when {
                            a.cancelled -> if (isAr) "ملغى" else "Cancelled"
                            a.published -> if (isAr) "منشور ✓" else "Published ✓"
                            else -> if (isAr) "مسودة" else "Draft"
                        }
                        FilterChip(
                            selected = a.published && !a.cancelled,
                            onClick = { viewModel.toggleAnnouncementPublishedAdmin(a, !a.published) },
                            label = { Text(statusBadge, style = MaterialTheme.typography.labelSmall) }
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = "${a.targetAudience} • ${a.priority} • ${a.targetSection.ifBlank { "home" }}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (a.scheduledDate.isNotBlank() || a.scheduledTime.isNotBlank()) {
                            Text(
                                listOf(a.scheduledDate, a.scheduledTime).filter { it.isNotBlank() }.joinToString(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Delivery & Error Log Section
        item {
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text(
                if (isAr) "سجل الإرسال والأخطاء (${dispatchLogs.size})" else "Delivery & Error Log (${dispatchLogs.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("admin_dispatch_logs_header")
            )
        }

        if (dispatchLogs.isEmpty()) {
            item {
                Text(
                    if (isAr) "لا توجد عمليات إرسال مسجلة بعد." else "No dispatch operations recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(dispatchLogs.take(25), key = { it.id }) { log ->
                val isErr = log.status == "failed" || log.status == "duplicate_blocked"
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isErr) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (log.status) {
                                "sent" -> Icons.Filled.CheckCircle
                                "scheduled" -> Icons.Filled.Schedule
                                "cancelled" -> Icons.Filled.Block
                                else -> Icons.Filled.ErrorOutline
                            },
                            contentDescription = log.status,
                            tint = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(log.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${log.status.uppercase()} • ${log.audience} • ${log.targetSection}" +
                                    if (log.scheduledFor.isNotBlank()) " • ${log.scheduledFor}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (log.errorMessage.isNotBlank()) {
                                Text(
                                    log.errorMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewDoc?.let { a ->
        AlertDialog(
            onDismissRequest = { previewDoc = null },
            title = { Text(if (isAr) "معاينة الإشعار" else "Notification Preview") },
            text = {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (a.imageUrl.startsWith("https://", ignoreCase = true)) {
                            AsyncImage(
                                model = a.imageUrl,
                                contentDescription = if (isAr) a.titleAr else a.titleEn,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(if (isAr) a.titleAr else a.titleEn.ifBlank { a.titleAr }, fontWeight = FontWeight.Bold)
                                Text(if (isAr) a.bodyAr else a.bodyEn.ifBlank { a.bodyAr }, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${a.targetAudience} • ${a.priority} • ${a.targetSection.ifBlank { "home" }}" +
                                        if (a.scheduledDate.isNotBlank() || a.scheduledTime.isNotBlank()) {
                                            " • ${a.scheduledDate} ${a.scheduledTime}".trim()
                                        } else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { previewDoc = null }) { Text(strings.closeBtn) } }
        )
    }

    pendingDeleteAnn?.let { a ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) a.titleAr else a.titleEn.ifBlank { a.titleAr },
            onConfirm = {
                viewModel.deleteAnnouncementAdmin(a.id, a.titleAr)
                pendingDeleteAnn = null
            },
            onDismiss = { pendingDeleteAnn = null }
        )
    }
}
